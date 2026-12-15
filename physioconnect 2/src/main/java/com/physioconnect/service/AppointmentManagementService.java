package com.physioconnect.service;

import com.physioconnect.dto.AppointmentResponse;
import com.physioconnect.entity.Appointment;
import com.physioconnect.entity.Doctor;
import com.physioconnect.entity.enums.AppointmentStatus;
import com.physioconnect.exception.BadRequestException;
import com.physioconnect.exception.ResourceNotFoundException;
import com.physioconnect.repository.AppointmentRepository;
import com.physioconnect.repository.DoctorRepository;
import com.physioconnect.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentManagementService {
    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;

    public AppointmentManagementService(
            AppointmentRepository appointmentRepository,
            DoctorRepository doctorRepository
    ) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
    }

    @Transactional(readOnly = true)
    public Page<AppointmentResponse> getDoctorAppointments(
            UserPrincipal principal, String status, Pageable pageable
    ) {
        Doctor doctor = doctorRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));

        Page<Appointment> appointments = hasText(status)
                ? appointmentRepository.findByDoctorIdAndStatus(doctor.getId(), parseStatus(status), pageable)
                : appointmentRepository.findByDoctorId(doctor.getId(), pageable);

        return appointments.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<AppointmentResponse> getAdminAppointments(String status, Pageable pageable) {
        Page<Appointment> appointments = hasText(status)
                ? appointmentRepository.findByStatus(parseStatus(status), pageable)
                : appointmentRepository.findAll(pageable);

        return appointments.map(this::toResponse);
    }

    private AppointmentResponse toResponse(Appointment appointment) {
        return AppointmentResponse.from(
                appointment,
                appointment.getStatus() == AppointmentStatus.PENDING_PAYMENT
                        ? appointment.getSlot().getHeldUntil()
                        : null
        );
    }

    private AppointmentStatus parseStatus(String status) {
        try {
            return AppointmentStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid appointment status filter");
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}