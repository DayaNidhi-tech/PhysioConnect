package com.physioconnect.service;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.physioconnect.dto.*;
import com.physioconnect.entity.Appointment;
import com.physioconnect.entity.Payment;
import com.physioconnect.entity.enums.AppointmentStatus;
import com.physioconnect.entity.enums.PaymentMethod;
import com.physioconnect.entity.enums.PaymentStatus;
import com.physioconnect.entity.enums.SlotStatus;
import com.physioconnect.exception.BadRequestException;
import com.physioconnect.exception.ResourceNotFoundException;
import com.physioconnect.repository.AppointmentRepository;
import com.physioconnect.repository.AppointmentStatusHistoryRepository;
import com.physioconnect.entity.AppointmentStatusHistory;
import com.physioconnect.repository.PaymentRepository;
import com.physioconnect.security.UserPrincipal;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HexFormat;

@Service
public class PaymentService {
    private final AppointmentRepository appointmentRepository;
    private final PaymentRepository paymentRepository;
    private final MailService mailService;
    private final AppointmentStatusHistoryRepository historyRepository;
    private final String razorpayKeyId;
    private final String razorpayKeySecret;
    private final String razorpayWebhookSecret;

    public PaymentService(AppointmentRepository appointmentRepository, PaymentRepository paymentRepository, MailService mailService, AppointmentStatusHistoryRepository historyRepository,
            @Value("${app.razorpay.key-id:}") String razorpayKeyId,
            @Value("${app.razorpay.key-secret:}") String razorpayKeySecret,
            @Value("${app.razorpay.webhook-secret:}") String razorpayWebhookSecret) {
        this.appointmentRepository = appointmentRepository;
        this.paymentRepository = paymentRepository;
        this.mailService = mailService;
        this.historyRepository = historyRepository;
        this.razorpayKeyId = razorpayKeyId;
        this.razorpayKeySecret = razorpayKeySecret;
        this.razorpayWebhookSecret = razorpayWebhookSecret;
    }

    @Transactional
    public PaymentOrderResponse createOrder(UserPrincipal principal, Long appointmentId) {
        Appointment appointment = appointmentRepository.findByIdForUpdate(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        ensurePatientOwnsAppointment(principal, appointment);
        ensurePendingAndHeld(appointment);
        Payment existing = paymentRepository.findByAppointmentId(appointmentId).orElse(null);
        if (existing != null && existing.getStatus() == PaymentStatus.SUCCESS)
            throw new BadRequestException("Payment for this appointment is already completed");
        if (existing != null && existing.getPaymentMethod() == PaymentMethod.RAZORPAY
                && existing.getRazorpayOrderId() != null && existing.getStatus() == PaymentStatus.PENDING)
            return PaymentOrderResponse.from(existing, razorpayKeyId);
        if (razorpayKeyId.isBlank() || razorpayKeySecret.isBlank())
            throw new BadRequestException("Razorpay payment configuration is not available");
        long amount;
        try { amount = appointment.getAmount().setScale(2, RoundingMode.UNNECESSARY).movePointRight(2).longValueExact(); }
        catch (ArithmeticException ex) { throw new BadRequestException("Appointment amount must be a valid INR amount"); }
        try {
            RazorpayClient client = new RazorpayClient(razorpayKeyId, razorpayKeySecret);
            JSONObject body = new JSONObject();
            body.put("amount", amount); body.put("currency", "INR");
            body.put("receipt", appointment.getReferenceNo()); body.put("partial_payment", false);
            Order order = client.orders.create(body);
            String orderId = String.valueOf(order.get("id"));
            Payment payment = existing == null ? Payment.builder().appointment(appointment).build() : existing;
            payment.setRazorpayOrderId(orderId); payment.setPaymentMethod(PaymentMethod.RAZORPAY);
            payment.setAmount(appointment.getAmount()); payment.setCurrency("INR"); payment.setStatus(PaymentStatus.PENDING);
            return PaymentOrderResponse.from(paymentRepository.save(payment), razorpayKeyId);
        } catch (RazorpayException ex) { throw new BadRequestException("Unable to create Razorpay order"); }
    }

    @Transactional
    public PaymentResponse verifyPayment(UserPrincipal principal, VerifyPaymentRequest request) {
        Payment payment = paymentRepository.findByRazorpayOrderId(request.razorpayOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment order not found"));
        ensurePatientOwnsAppointment(principal, payment.getAppointment());
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            if (request.razorpayPaymentId().equals(payment.getRazorpayPaymentId())) return PaymentResponse.from(payment);
            throw new BadRequestException("This payment has already been completed");
        }
        String expected = hmac(request.razorpayOrderId() + "|" + request.razorpayPaymentId(), razorpayKeySecret);
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                request.razorpaySignature().getBytes(StandardCharsets.UTF_8)))
            throw new BadRequestException("Invalid Razorpay payment signature");
        Appointment appointment = payment.getAppointment();
        ensurePendingAndHeld(appointment);
        payment.setRazorpayPaymentId(request.razorpayPaymentId());
        payment.setRazorpaySignature(request.razorpaySignature());
        payment.setStatus(PaymentStatus.SUCCESS);
        payment = paymentRepository.save(payment);
        confirmAppointment(appointment);
        return PaymentResponse.from(payment);
    }

    @Transactional
    public PaymentResponse payAtClinic(UserPrincipal principal, Long appointmentId) {
        Appointment appointment = appointmentRepository.findByIdForUpdate(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        ensurePatientOwnsAppointment(principal, appointment);
        ensurePendingAndHeld(appointment);
        Payment payment = paymentRepository.findByAppointmentId(appointmentId).orElse(null);
        if (payment != null && payment.getStatus() == PaymentStatus.SUCCESS)
            throw new BadRequestException("Payment is already completed");
        if (payment == null) payment = Payment.builder().appointment(appointment).build();
        payment.setPaymentMethod(PaymentMethod.PAY_AT_CLINIC);
        payment.setRazorpayOrderId(null);
        payment.setAmount(appointment.getAmount());
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.PENDING);
        payment = paymentRepository.save(payment);
        confirmAppointment(appointment);
        return PaymentResponse.from(payment);
    }

    @Transactional(readOnly = true)
    public Page<PaymentResponse> getMyPayments(UserPrincipal principal, Pageable pageable) {
        return paymentRepository.findByAppointmentPatientUserId(principal.getId(), pageable)
                .map(PaymentResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<PaymentResponse> getDoctorPayments(UserPrincipal principal, Pageable pageable) {
        if (!hasRole(principal, "ROLE_DOCTOR"))
            throw new BadRequestException("Only doctors can view their payment records");
        return paymentRepository.findByAppointmentDoctorUserId(principal.getId(), pageable)
                .map(PaymentResponse::from);
    }

    @Transactional(readOnly = true)
    public DoctorEarningsResponse getDoctorEarnings(UserPrincipal principal) {
        if (!hasRole(principal, "ROLE_DOCTOR"))
            throw new BadRequestException("Only doctors can view earnings");
        BigDecimal total = paymentRepository.sumDoctorSuccessfulPayments(principal.getId());
        long count = paymentRepository.countByAppointmentDoctorUserIdAndStatus(principal.getId(), PaymentStatus.SUCCESS);
        return new DoctorEarningsResponse(total == null ? BigDecimal.ZERO : total, count);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPayment(UserPrincipal principal, Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        boolean admin = hasRole(principal, "ROLE_ADMIN");
        if (!admin && !payment.getAppointment().getPatient().getUser().getId().equals(principal.getId()))
            throw new BadRequestException("You are not authorized to view this payment");
        return PaymentResponse.from(payment);
    }

    @Transactional(readOnly = true)
    public Page<PaymentResponse> searchAdminPayments(String status, String method,
            LocalDate fromDate, LocalDate toDate, Long doctorId, Long locationId, Pageable pageable) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate))
            throw new BadRequestException("From date cannot be after to date");
        PaymentStatus paymentStatus = null;
        PaymentMethod paymentMethod = null;
        try { if (status != null && !status.isBlank()) paymentStatus = PaymentStatus.valueOf(status.toUpperCase()); }
        catch (IllegalArgumentException ex) { throw new BadRequestException("Invalid payment status"); }
        try { if (method != null && !method.isBlank()) paymentMethod = PaymentMethod.valueOf(method.toUpperCase()); }
        catch (IllegalArgumentException ex) { throw new BadRequestException("Invalid payment method"); }
        LocalDateTime from = fromDate == null ? null : fromDate.atStartOfDay();
        LocalDateTime to = toDate == null ? null : toDate.plusDays(1).atStartOfDay();
        return paymentRepository.searchAdminPayments(paymentStatus, paymentMethod, from, to, doctorId, locationId, pageable)
                .map(PaymentResponse::from);
    }

    @Transactional
    public PaymentResponse markPayAtClinicPaid(Long id) {
        Payment payment = paymentRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        if (payment.getPaymentMethod() != PaymentMethod.PAY_AT_CLINIC)
            throw new BadRequestException("Only Pay-at-Clinic payments can be settled here");
        if (payment.getStatus() == PaymentStatus.SUCCESS) return PaymentResponse.from(payment);
        if (payment.getStatus() != PaymentStatus.PENDING)
            throw new BadRequestException("Only pending payments can be settled");
        if (payment.getAppointment().getStatus() != AppointmentStatus.COMPLETED)
            throw new BadRequestException("Pay-at-Clinic can be marked paid only after the appointment is completed");
        payment.setStatus(PaymentStatus.SUCCESS);
        return PaymentResponse.from(paymentRepository.save(payment));
    }

    @Transactional
    public void handleWebhook(String payload, String signature) {
        if (razorpayWebhookSecret.isBlank())
            throw new BadRequestException("Razorpay webhook secret is not configured");
        String expected = hmac(payload, razorpayWebhookSecret);
        if (signature == null || !MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8)))
            throw new BadRequestException("Invalid Razorpay webhook signature");

        JSONObject event = new JSONObject(payload);
        String eventName = event.optString("event");
        if (!"payment.captured".equals(eventName) && !"payment.failed".equals(eventName)) return;
        JSONObject paymentEntity = event.getJSONObject("payload")
                .getJSONObject("payment").getJSONObject("entity");
        String orderId = paymentEntity.getString("order_id");
        String paymentId = paymentEntity.getString("id");
        long amountInPaise = paymentEntity.getLong("amount");
        String currency = paymentEntity.optString("currency", "INR");

        Payment payment = paymentRepository.findByRazorpayOrderIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment order not found"));
        if (payment.getStatus() == PaymentStatus.SUCCESS || payment.getStatus() == PaymentStatus.REFUNDED) return;
        long expectedAmount = payment.getAmount().movePointRight(2).longValueExact();
        if (amountInPaise != expectedAmount || !"INR".equals(currency))
            throw new BadRequestException("Webhook payment amount or currency does not match the order");

        if ("payment.failed".equals(eventName)) {
            if (payment.getStatus() == PaymentStatus.PENDING) {
                payment.setRazorpayPaymentId(paymentId);
                payment.setStatus(PaymentStatus.FAILED);
                paymentRepository.save(payment);
                mailService.send(payment.getAppointment().getPatient().getUser().getEmail(),
                        "Payment unsuccessful - PhysioConnect",
                        "Payment for appointment " + payment.getAppointment().getReferenceNo()
                                + " was unsuccessful. You can retry payment while the appointment hold is active.");
            }
            return;
        }

        Appointment appointment = payment.getAppointment();
        boolean holdStillValid = appointment.getStatus() == AppointmentStatus.PENDING_PAYMENT
                && appointment.getSlot().getStatus() == SlotStatus.HELD
                && appointment.getSlot().getHeldUntil() != null
                && appointment.getSlot().getHeldUntil().isAfter(LocalDateTime.now());

        payment.setRazorpayPaymentId(paymentId);
        if (holdStillValid) {
            payment.setStatus(PaymentStatus.SUCCESS);
            paymentRepository.save(payment);
            confirmAppointment(appointment);
            return;
        }

        try {
            RazorpayClient client = new RazorpayClient(razorpayKeyId, razorpayKeySecret);
            JSONObject refundRequest = new JSONObject();
            refundRequest.put("amount", expectedAmount);
            refundRequest.put("speed", "normal");
            refundRequest.put("receipt", "EXPIRED-" + appointment.getReferenceNo());
            com.razorpay.Refund refund = client.payments.refund(paymentId, refundRequest);
            payment.setRazorpayRefundId(String.valueOf(refund.get("id")));
            payment.setStatus(PaymentStatus.REFUNDED);
            paymentRepository.save(payment);
        } catch (RazorpayException ex) {
            throw new BadRequestException("Captured payment could not be refunded automatically; webhook will be retried");
        }
    }

    @Transactional
    public PaymentResponse refundPayment(Long paymentId, String reason) {
        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        if (payment.getStatus() == PaymentStatus.REFUNDED) return PaymentResponse.from(payment);
        if (payment.getStatus() != PaymentStatus.SUCCESS)
            throw new BadRequestException("Only successful payments can be refunded");
        if (payment.getAppointment().getStatus() != AppointmentStatus.CANCELLED)
            throw new BadRequestException("Only cancelled appointments are eligible for refund");
        if (payment.getPaymentMethod() != PaymentMethod.RAZORPAY || payment.getRazorpayPaymentId() == null)
            throw new BadRequestException("Only Razorpay payments can be refunded through this workflow");
        if (razorpayKeyId.isBlank() || razorpayKeySecret.isBlank())
            throw new BadRequestException("Razorpay payment configuration is not available");
        try {
            RazorpayClient client = new RazorpayClient(razorpayKeyId, razorpayKeySecret);
            JSONObject request = new JSONObject();
            request.put("amount", payment.getAmount().movePointRight(2).longValueExact());
            request.put("speed", "normal");
            request.put("receipt", "REF-" + payment.getAppointment().getReferenceNo());
            JSONObject notes = new JSONObject();
            notes.put("reason", reason == null || reason.isBlank() ? "Appointment cancellation" : reason.trim());
            request.put("notes", notes);
            com.razorpay.Refund refund = client.payments.refund(payment.getRazorpayPaymentId(), request);
            payment.setRazorpayRefundId(String.valueOf(refund.get("id")));
            payment.setStatus(PaymentStatus.REFUNDED);
            return PaymentResponse.from(paymentRepository.save(payment));
        } catch (RazorpayException | ArithmeticException ex) {
            throw new BadRequestException("Unable to initiate Razorpay refund");
        }
    }

    private void confirmAppointment(Appointment appointment) {
        AppointmentStatus previousStatus = appointment.getStatus();
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        appointment.getSlot().setStatus(SlotStatus.BOOKED);
        appointment.getSlot().setHeldUntil(null);
        appointmentRepository.save(appointment);
        historyRepository.save(AppointmentStatusHistory.builder()
                .appointment(appointment)
                .previousStatus(previousStatus.name())
                .newStatus(AppointmentStatus.CONFIRMED.name())
                .action("PAYMENT_CONFIRMED")
                .actorUserId(appointment.getPatient().getUser().getId())
                .notes("Appointment confirmed after successful payment or Pay-at-Clinic selection")
                .build());
        String appointmentInfo = appointment.getReferenceNo() + " on " + appointment.getSlot().getSlotDate()
                + " at " + appointment.getSlot().getStartTime() + " (" + appointment.getLocation().getName() + ")";
        mailService.send(appointment.getPatient().getUser().getEmail(), "Appointment confirmed - PhysioConnect",
                "Your appointment is confirmed: " + appointmentInfo + ".");
        mailService.send(appointment.getDoctor().getUser().getEmail(), "New confirmed appointment - PhysioConnect",
                "A patient appointment has been confirmed: " + appointmentInfo + ".");
        Payment completedPayment = paymentRepository.findByAppointmentId(appointment.getId()).orElse(null);
        if (completedPayment != null && completedPayment.getStatus() == PaymentStatus.SUCCESS) {
            mailService.send(appointment.getPatient().getUser().getEmail(), "Payment receipt - PhysioConnect",
                    "We received INR " + completedPayment.getAmount() + " for appointment "
                            + appointment.getReferenceNo() + ". Payment ID: " + completedPayment.getId() + ".");
        } else {
            mailService.send(appointment.getPatient().getUser().getEmail(), "Pay-at-Clinic selected - PhysioConnect",
                    "Your appointment " + appointment.getReferenceNo()
                            + " is confirmed. Payment of INR " + appointment.getAmount() + " is due at the clinic.");
        }
    }
    private void ensurePendingAndHeld(Appointment a) {
        if (a.getStatus() != AppointmentStatus.PENDING_PAYMENT)
            throw new BadRequestException("Payment can only be made for a pending appointment");
        if (a.getSlot().getHeldUntil() == null || !a.getSlot().getHeldUntil().isAfter(LocalDateTime.now()))
            throw new BadRequestException("The appointment hold has expired. Please book again");
        if (a.getAmount() == null || a.getAmount().compareTo(BigDecimal.ZERO) <= 0)
            throw new BadRequestException("Appointment amount must be greater than zero");
    }
    private void ensurePatientOwnsAppointment(UserPrincipal p, Appointment a) {
        if (!hasRole(p, "ROLE_PATIENT") || !a.getPatient().getUser().getId().equals(p.getId()))
            throw new BadRequestException("You are not authorized to access this payment");
    }
    private boolean hasRole(UserPrincipal p, String role) {
        return p.getAuthorities().stream().anyMatch(a -> role.equals(a.getAuthority()));
    }
    private String hmac(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) { throw new BadRequestException("Unable to verify payment signature"); }
    }
}
