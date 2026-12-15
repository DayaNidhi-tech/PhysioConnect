package com.physioconnect.service;

import com.physioconnect.dto.VerifyPaymentRequest;
import com.physioconnect.entity.Appointment;
import com.physioconnect.entity.Patient;
import com.physioconnect.entity.Payment;
import com.physioconnect.entity.TimeSlot;
import com.physioconnect.entity.User;
import com.physioconnect.entity.enums.AppointmentStatus;
import com.physioconnect.entity.enums.PaymentStatus;
import com.physioconnect.entity.enums.Role;
import com.physioconnect.entity.enums.SlotStatus;
import com.physioconnect.exception.BadRequestException;
import com.physioconnect.repository.AppointmentRepository;
import com.physioconnect.repository.PaymentRepository;
import com.physioconnect.repository.TimeSlotRepository;
import com.physioconnect.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentServiceVerificationTest {
    private static final String KEY_ID = "rzp_test_key";
    private static final String KEY_SECRET = "test-secret";
    private static final String ORDER_ID = "order_test_123";
    private static final String PAYMENT_ID = "pay_test_456";

    private AppointmentRepository appointmentRepository;
    private PaymentRepository paymentRepository;
    private TimeSlotRepository timeSlotRepository;
    private RazorpayGateway razorpayGateway;
    private PaymentService paymentService;
    private Appointment appointment;
    private Payment payment;

    @BeforeEach
    void setUp() {
        appointmentRepository = mock(AppointmentRepository.class);
        paymentRepository = mock(PaymentRepository.class);
        timeSlotRepository = mock(TimeSlotRepository.class);
        razorpayGateway = mock(RazorpayGateway.class);
        paymentService = new PaymentService(
                appointmentRepository, paymentRepository, timeSlotRepository,
                KEY_ID, KEY_SECRET, razorpayGateway
        );

        User patientUser = User.builder().id(10L).email("patient@example.com")
                .passwordHash("hash").role(Role.PATIENT).isActive(true).build();
        Patient patient = Patient.builder().id(20L).user(patientUser).build();
        TimeSlot slot = TimeSlot.builder().id(30L).status(SlotStatus.HELD)
                .heldUntil(LocalDateTime.now().plusMinutes(5)).build();
        appointment = Appointment.builder().id(100L).referenceNo("PC-100")
                .patient(patient).slot(slot).status(AppointmentStatus.PENDING_PAYMENT)
                .amount(new BigDecimal("125.00")).build();
        payment = Payment.builder().id(200L).appointment(appointment)
                .razorpayOrderId(ORDER_ID).amount(new BigDecimal("125.00"))
                .currency("INR").status(PaymentStatus.PENDING).build();

        when(paymentRepository.findByRazorpayOrderId(ORDER_ID)).thenReturn(Optional.of(payment));
        when(paymentRepository.findByRazorpayOrderIdForUpdate(ORDER_ID)).thenReturn(Optional.of(payment));
        when(appointmentRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(appointment));
    }

    @Test
    void rejectsInvalidCheckoutSignatureBeforeCallingRazorpay() {
        VerifyPaymentRequest request = new VerifyPaymentRequest(ORDER_ID, PAYMENT_ID, "invalid-signature");

        assertThrows(BadRequestException.class,
                () -> paymentService.verifyPayment(patientPrincipal(), request));

        verifyNoInteractions(razorpayGateway);
        assertEquals(PaymentStatus.PENDING, payment.getStatus());
        assertEquals(AppointmentStatus.PENDING_PAYMENT, appointment.getStatus());
    }

    @Test
    void rejectsRazorpayOrderMismatch() throws Exception {
        VerifyPaymentRequest request = validRequest();
        when(razorpayGateway.fetchPayment(KEY_ID, KEY_SECRET, PAYMENT_ID))
                .thenReturn(new RazorpayGateway.PaymentDetails("order_other", 12500L, "INR", "captured"));

        assertThrows(BadRequestException.class,
                () -> paymentService.verifyPayment(patientPrincipal(), request));

        assertEquals(PaymentStatus.PENDING, payment.getStatus());
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void rejectsAmountOrCurrencyMismatch() throws Exception {
        VerifyPaymentRequest request = validRequest();
        when(razorpayGateway.fetchPayment(KEY_ID, KEY_SECRET, PAYMENT_ID))
                .thenReturn(new RazorpayGateway.PaymentDetails(ORDER_ID, 12499L, "INR", "captured"));

        assertThrows(BadRequestException.class,
                () -> paymentService.verifyPayment(patientPrincipal(), request));

        verify(timeSlotRepository, never()).save(any());
        assertEquals(AppointmentStatus.PENDING_PAYMENT, appointment.getStatus());
    }

    @Test
    void rejectsPaymentThatHasNotBeenCaptured() throws Exception {
        VerifyPaymentRequest request = validRequest();
        when(razorpayGateway.fetchPayment(KEY_ID, KEY_SECRET, PAYMENT_ID))
                .thenReturn(new RazorpayGateway.PaymentDetails(ORDER_ID, 12500L, "INR", "authorized"));

        assertThrows(BadRequestException.class,
                () -> paymentService.verifyPayment(patientPrincipal(), request));

        assertEquals(PaymentStatus.PENDING, payment.getStatus());
        verify(timeSlotRepository, never()).save(any());
    }

    @Test
    void confirmsAppointmentOnlyAfterCapturedPaymentMatches() throws Exception {
        VerifyPaymentRequest request = validRequest();
        when(razorpayGateway.fetchPayment(KEY_ID, KEY_SECRET, PAYMENT_ID))
                .thenReturn(new RazorpayGateway.PaymentDetails(ORDER_ID, 12500L, "INR", "captured"));

        paymentService.verifyPayment(patientPrincipal(), request);

        assertEquals(PaymentStatus.SUCCESS, payment.getStatus());
        assertEquals(PAYMENT_ID, payment.getRazorpayPaymentId());
        assertEquals(AppointmentStatus.CONFIRMED, appointment.getStatus());
        assertEquals(SlotStatus.BOOKED, appointment.getSlot().getStatus());
        assertNull(appointment.getSlot().getHeldUntil());
        verify(paymentRepository).save(payment);
        verify(timeSlotRepository).save(appointment.getSlot());
        verify(appointmentRepository).save(appointment);
    }

    @Test
    void acceptsSameSuccessfulCallbackWithoutRepeatingRazorpayVerification() {
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setRazorpayPaymentId(PAYMENT_ID);
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        VerifyPaymentRequest request = validRequest();

        assertDoesNotThrow(() -> paymentService.verifyPayment(patientPrincipal(), request));

        verifyNoInteractions(razorpayGateway);
        verify(timeSlotRepository, never()).save(any());
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void rejectsSuccessfulOrderWhenCallbackUsesDifferentPaymentId() {
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setRazorpayPaymentId("pay_original");
        VerifyPaymentRequest request = validRequest();

        assertThrows(BadRequestException.class,
                () -> paymentService.verifyPayment(patientPrincipal(), request));

        verifyNoInteractions(razorpayGateway);
    }

    private VerifyPaymentRequest validRequest() {
        try {
            String payload = ORDER_ID + "|" + PAYMENT_ID;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(KEY_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String signature = HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
            return new VerifyPaymentRequest(ORDER_ID, PAYMENT_ID, signature);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to create test signature", ex);
        }
    }

    private UserPrincipal patientPrincipal() {
        User user = appointment.getPatient().getUser();
        return UserPrincipal.from(user);
    }
}