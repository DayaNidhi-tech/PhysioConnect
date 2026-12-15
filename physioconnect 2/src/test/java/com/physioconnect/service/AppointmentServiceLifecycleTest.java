package com.physioconnect.service;

import com.physioconnect.dto.AppointmentResponse;
import com.physioconnect.dto.UpdateAppointmentStatusRequest;
import com.physioconnect.entity.*;
import com.physioconnect.entity.enums.AppointmentStatus;
import com.physioconnect.entity.enums.Role;
import com.physioconnect.entity.enums.SlotStatus;
import com.physioconnect.exception.BadRequestException;
import com.physioconnect.repository.*;
import com.physioconnect.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceLifecycleTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private PatientRepository patientRepository;
    @Mock private DoctorRepository doctorRepository;
    @Mock private LocationRepository locationRepository;
    @Mock private PhysioServiceRepository physioServiceRepository;
    @Mock private TimeSlotRepository timeSlotRepository;

    private AppointmentService appointmentService;
    private Appointment appointment;
    private TimeSlot slot;
    private Patient patient;
    private Doctor doctor;
    private Location location;
    private PhysioService service;

    @BeforeEach
    void setUp() {
        appointmentService = new AppointmentService(
                appointmentRepository,
                patientRepository,
                doctorRepository,
                locationRepository,
                physioServiceRepository,
                timeSlotRepository
        );

        User patientUser = user(10L, Role.PATIENT);
        User doctorUser = user(20L, Role.DOCTOR);
        patient = Patient.builder().id(30L).user(patientUser).build();
        doctor = Doctor.builder().id(40L).user(doctorUser).build();
        location = Location.builder().id(50L).name("Main Clinic").build();
        service = PhysioService.builder().id(60L).name("Physiotherapy").build();

        slot = TimeSlot.builder()
                .id(70L)
                .doctor(doctor)
                .location(location)
                .slotDate(LocalDate.now().minusDays(1))
                .startTime(LocalTime.of(10, 0))
                .endTime(LocalTime.of(11, 0))
                .status(SlotStatus.BOOKED)
                .build();

        appointment = Appointment.builder()
                .id(80L)
                .referenceNo("PHY-80-TEST")
                .patient(patient)
                .doctor(doctor)
                .location(location)
                .service(service)
                .slot(slot)
                .status(AppointmentStatus.CONFIRMED)
                .amount(new BigDecimal("500.00"))
                .rescheduleCount(0)
                .build();
    }

    @Test
    void assignedDoctorCanMarkPastConfirmedAppointmentCompleted() {
        when(appointmentRepository.findByIdForUpdate(80L)).thenReturn(Optional.of(appointment));
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AppointmentResponse response = appointmentService.updateAppointmentStatus(
                UserPrincipal.from(doctor.getUser()),
                80L,
                new UpdateAppointmentStatusRequest("COMPLETED")
        );

        assertEquals("COMPLETED", response.status());
        verify(appointmentRepository).save(appointment);
    }

    @Test
    void doctorCannotUpdateAnotherDoctorsAppointment() {
        when(appointmentRepository.findByIdForUpdate(80L)).thenReturn(Optional.of(appointment));
        User otherDoctor = user(21L, Role.DOCTOR);

        assertThrows(BadRequestException.class, () -> appointmentService.updateAppointmentStatus(
                UserPrincipal.from(otherDoctor),
                80L,
                new UpdateAppointmentStatusRequest("COMPLETED")
        ));

        verify(appointmentRepository, never()).save(any(Appointment.class));
    }

    @Test
    void patientCannotUpdateAppointmentStatus() {
        when(appointmentRepository.findByIdForUpdate(80L)).thenReturn(Optional.of(appointment));

        assertThrows(BadRequestException.class, () -> appointmentService.updateAppointmentStatus(
                UserPrincipal.from(patient.getUser()),
                80L,
                new UpdateAppointmentStatusRequest("COMPLETED")
        ));

        verify(appointmentRepository, never()).save(any(Appointment.class));
    }

    @Test
    void appointmentCannotBeMarkedCompletedBeforeItsScheduledTime() {
        slot.setSlotDate(LocalDate.now().plusDays(1));
        when(appointmentRepository.findByIdForUpdate(80L)).thenReturn(Optional.of(appointment));

        assertThrows(BadRequestException.class, () -> appointmentService.updateAppointmentStatus(
                UserPrincipal.from(doctor.getUser()),
                80L,
                new UpdateAppointmentStatusRequest("COMPLETED")
        ));

        verify(appointmentRepository, never()).save(any(Appointment.class));
    }

    @Test
    void patientCanCancelOwnedConfirmedAppointmentAndReleaseItsSlot() {
        slot.setSlotDate(LocalDate.now().plusDays(1));
        slot.setStartTime(LocalTime.now().plusHours(8));
        slot.setStatus(SlotStatus.BOOKED);
        when(appointmentRepository.findByIdForUpdate(80L)).thenReturn(Optional.of(appointment));
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AppointmentResponse response = appointmentService.cancelAppointment(
                UserPrincipal.from(patient.getUser()),
                80L
        );

        assertEquals("CANCELLED", response.status());
        assertEquals(SlotStatus.AVAILABLE, slot.getStatus());
        verify(timeSlotRepository).save(slot);
        verify(appointmentRepository).save(appointment);
    }

    private User user(Long id, Role role) {
        return User.builder()
                .id(id)
                .fullName(role.name() + " User")
                .email(role.name().toLowerCase() + id + "@example.com")
                .phone("9876543210")
                .passwordHash("test-hash")
                .role(role)
                .isActive(true)
                .build();
    }
}
