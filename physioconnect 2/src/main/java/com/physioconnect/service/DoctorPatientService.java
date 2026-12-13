package com.physioconnect.service;

import com.physioconnect.dto.AppointmentResponse;
import com.physioconnect.dto.DoctorPatientResponse;
import com.physioconnect.entity.enums.AppointmentStatus;
import com.physioconnect.exception.BadRequestException;
import com.physioconnect.repository.AppointmentRepository;
import com.physioconnect.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DoctorPatientService {
    private final AppointmentRepository appointments;
    public DoctorPatientService(AppointmentRepository appointments) { this.appointments=appointments; }

    @Transactional(readOnly=true)
    public Page<DoctorPatientResponse> getPatients(UserPrincipal principal, Pageable pageable) {
        ensureDoctor(principal);
        return appointments.findPatientsForDoctor(principal.getId(),pageable).map(DoctorPatientResponse::from);
    }

    @Transactional(readOnly=true)
    public Page<AppointmentResponse> getPatientHistory(UserPrincipal principal, Long patientId, Pageable pageable) {
        ensureDoctor(principal);
        return appointments.findDoctorPatientAppointments(principal.getId(),patientId,pageable)
                .map(a -> AppointmentResponse.from(a,a.getStatus()==AppointmentStatus.PENDING_PAYMENT?a.getSlot().getHeldUntil():null));
    }

    private void ensureDoctor(UserPrincipal principal) {
        if(principal.getAuthorities().stream().noneMatch(a -> "ROLE_DOCTOR".equals(a.getAuthority())))
            throw new BadRequestException("Only doctors can access patient records");
    }
}
