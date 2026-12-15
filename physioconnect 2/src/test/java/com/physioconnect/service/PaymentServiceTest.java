package com.physioconnect.service;

import com.physioconnect.entity.Appointment;
import com.physioconnect.entity.Patient;
import com.physioconnect.entity.TimeSlot;
import com.physioconnect.entity.enums.SlotStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.physioconnect.entity.User;
import com.physioconnect.entity.enums.AppointmentStatus;
import com.physioconnect.entity.enums.Role;
import com.physioconnect.exception.BadRequestException;
import com.physioconnect.repository.AppointmentRepository;
import com.physioconnect.repository.PaymentRepository;
import com.physioconnect.repository.TimeSlotRepository;
import com.physioconnect.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class PaymentServiceTest {
    private AppointmentRepository appointmentRepository;
    private PaymentRepository paymentRepository;
    private TimeSlotRepository timeSlotRepository;
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        appointmentRepository = mock(AppointmentRepository.class);
        paymentRepository = mock(PaymentRepository.class);
        timeSlotRepository = mock(TimeSlotRepository.class);
        paymentService = new PaymentService(
                appointmentRepository, paymentRepository, timeSlotRepository, "", ""
        );
    }

    @Test
    void rejectsNonPatientBeforeCheckingPaymentState() {
        Appointment appointment = appointment(100L, 10L, AppointmentStatus.PENDING_PAYMENT);
        when(appointmentRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(appointment));

        assertThrows(BadRequestException.class,
                () -> paymentService.createOrder(principal(10L, Role.DOCTOR), 100L));

        verifyNoInteractions(paymentRepository, timeSlotRepository);
    }

    @Test
    void rejectsPatientPayingForAnotherPatientsAppointment() {
        Appointment appointment = appointment(100L, 11L, AppointmentStatus.PENDING_PAYMENT);
        when(appointmentRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(appointment));

        assertThrows(BadRequestException.class,
                () -> paymentService.createOrder(principal(10L, Role.PATIENT), 100L));

        verifyNoInteractions(paymentRepository, timeSlotRepository);
    }

    @Test
    void rejectsPaymentForAppointmentThatIsNotPending() {
        Appointment appointment = appointment(100L, 10L, AppointmentStatus.CONFIRMED);
        when(appointmentRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(appointment));

        assertThrows(BadRequestException.class,
                () -> paymentService.createOrder(principal(10L, Role.PATIENT), 100L));

        verifyNoInteractions(paymentRepository, timeSlotRepository);
    }

    @Test
    void rejectsOrderWhenAppointmentSlotHoldHasExpired() {
        Appointment appointment = appointment(100L, 10L, AppointmentStatus.PENDING_PAYMENT);
        appointment.setAmount(new BigDecimal("100.00"));
        appointment.setSlot(TimeSlot.builder()
                .id(30L)
                .status(SlotStatus.HELD)
                .heldUntil(LocalDateTime.now().minusSeconds(1))
                .build());
        when(appointmentRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(appointment));

        assertThrows(BadRequestException.class,
                () -> paymentService.createOrder(principal(10L, Role.PATIENT), 100L));

        verifyNoInteractions(paymentRepository, timeSlotRepository);
    }

    @Test
    void rejectsZeroValueAppointmentBeforeCreatingPaymentOrder() {
        Appointment appointment = appointment(100L, 10L, AppointmentStatus.PENDING_PAYMENT);
        appointment.setAmount(BigDecimal.ZERO);
        appointment.setSlot(TimeSlot.builder()
                .id(30L)
                .status(SlotStatus.HELD)
                .heldUntil(LocalDateTime.now().plusMinutes(5))
                .build());
        when(appointmentRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(appointment));

        assertThrows(BadRequestException.class,
                () -> paymentService.createOrder(principal(10L, Role.PATIENT), 100L));

        verifyNoInteractions(paymentRepository, timeSlotRepository);
    }

    private Appointment appointment(Long appointmentId, Long ownerId, AppointmentStatus status) {
        Patient patient = Patient.builder()
                .id(ownerId + 100L)
                .user(user(ownerId, Role.PATIENT))
                .build();
        return Appointment.builder()
                .id(appointmentId)
                .patient(patient)
                .status(status)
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
