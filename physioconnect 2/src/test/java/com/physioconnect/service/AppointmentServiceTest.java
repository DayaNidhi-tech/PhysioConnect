package com.physioconnect.service;

import com.physioconnect.dto.UpdateAppointmentStatusRequest;
import com.physioconnect.entity.Appointment;
import com.physioconnect.entity.Doctor;
import com.physioconnect.entity.Patient;
import com.physioconnect.entity.TimeSlot;
import com.physioconnect.entity.User;
import com.physioconnect.entity.enums.AppointmentStatus;
import com.physioconnect.entity.enums.Role;
import com.physioconnect.exception.BadRequestException;
import com.physioconnect.repository.AppointmentRepository;
import com.physioconnect.repository.DoctorRepository;
import com.physioconnect.repository.LocationRepository;
import com.physioconnect.repository.PatientRepository;
import com.physioconnect.repository.PhysioServiceRepository;
import com.physioconnect.repository.TimeSlotRepository;
import com.physioconnect.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class AppointmentServiceTest {
    private AppointmentRepository appointmentRepository;
    private PatientRepository patientRepository;
    private DoctorRepository doctorRepository;
    private LocationRepository locationRepository;
    private PhysioServiceRepository physioServiceRepository;
    private TimeSlotRepository timeSlotRepository;
    private AppointmentService appointmentService;

    @BeforeEach
    void setUp() {
        appointmentRepository = mock(AppointmentRepository.class);
        patientRepository = mock(PatientRepository.class);
        doctorRepository = mock(DoctorRepository.class);
        locationRepository = mock(LocationRepository.class);
        physioServiceRepository = mock(PhysioServiceRepository.class);
        timeSlotRepository = mock(TimeSlotRepository.class);
        appointmentService = new AppointmentService(
                appointmentRepository, patientRepository, doctorRepository,
                locationRepository, physioServiceRepository, timeSlotRepository
        );
    }

    @Test
    void patientCannotChangeAppointmentCompletionStatus() {
        Appointment appointment = appointment(100L, 22L);
        when(appointmentRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(appointment));

        assertThrows(BadRequestException.class, () -> appointmentService.updateAppointmentStatus(
                principal(10L, Role.PATIENT), 100L, new UpdateAppointmentStatusRequest("COMPLETED")
        ));

        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void doctorCannotChangeAnotherDoctorsAppointmentStatus() {
        Appointment appointment = appointment(100L, 22L);
        when(appointmentRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(appointment));

        assertThrows(BadRequestException.class, () -> appointmentService.updateAppointmentStatus(
                principal(11L, Role.DOCTOR), 100L, new UpdateAppointmentStatusRequest("NO_SHOW")
        ));

        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void patientCannotCancelAnotherPatientsAppointment() {
        Appointment appointment = appointment(100L, 22L);
        when(appointmentRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(appointment));

        assertThrows(BadRequestException.class, () ->
                appointmentService.cancelAppointment(principal(11L, Role.PATIENT), 100L));

        verify(appointmentRepository, never()).save(any());
        verifyNoInteractions(timeSlotRepository);
    }

    private Appointment appointment(Long id, Long doctorUserId) {
        User doctorUser = user(doctorUserId, Role.DOCTOR);
        Doctor doctor = Doctor.builder().id(22L).user(doctorUser).build();
        User patientUser = user(10L, Role.PATIENT);
        Patient patient = Patient.builder().id(20L).user(patientUser).build();
        return Appointment.builder()
                .id(id)
                .doctor(doctor)
                .patient(patient)
                .slot(TimeSlot.builder().id(30L).build())
                .status(AppointmentStatus.CONFIRMED)
                .build();
    }

    private UserPrincipal principal(Long id, Role role) {
        return UserPrincipal.from(user(id, role));
    }

    private User user(Long id, Role role) {
        return User.builder()
                .id(id)
                .email("user" + id + "@example.com")
                .passwordHash("test-hash")
                .role(role)
                .isActive(true)
                .build();
    }
}
