package com.physioconnect.service;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.physioconnect.dto.PaymentOrderResponse;
import com.physioconnect.dto.VerifyPaymentRequest;
import com.physioconnect.entity.Appointment;
import com.physioconnect.entity.Payment;
import com.physioconnect.entity.enums.AppointmentStatus;
import com.physioconnect.entity.enums.PaymentStatus;
import com.physioconnect.entity.enums.SlotStatus;
import com.physioconnect.exception.BadRequestException;
import com.physioconnect.exception.ResourceNotFoundException;
import com.physioconnect.repository.AppointmentRepository;
import com.physioconnect.repository.PaymentRepository;
import com.physioconnect.repository.TimeSlotRepository;
import com.physioconnect.security.UserPrincipal;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;

@Service
public class PaymentService {
    private final AppointmentRepository appointmentRepository;
    private final PaymentRepository paymentRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final String razorpayKeyId;
    private final String razorpayKeySecret;

    public PaymentService(
            AppointmentRepository appointmentRepository,
            PaymentRepository paymentRepository,
            TimeSlotRepository timeSlotRepository,
            @Value("${app.razorpay.key-id:}") String razorpayKeyId,
            @Value("${app.razorpay.key-secret:}") String razorpayKeySecret
    ) {
        this.appointmentRepository = appointmentRepository;
        this.paymentRepository = paymentRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.razorpayKeyId = razorpayKeyId;
        this.razorpayKeySecret = razorpayKeySecret;
    }

    @Transactional
    public PaymentOrderResponse createOrder(UserPrincipal principal, Long appointmentId) {
        Appointment appointment = appointmentRepository.findByIdForUpdate(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        ensurePatientOwnsAppointment(principal, appointment);

        if (appointment.getStatus() != AppointmentStatus.PENDING_PAYMENT) {
            throw new BadRequestException("Payment can only be initiated for a pending-payment appointment");
        }
        LocalDateTime now = LocalDateTime.now();
        if (appointment.getSlot().getStatus() != SlotStatus.HELD
                || appointment.getSlot().getHeldUntil() == null
                || !appointment.getSlot().getHeldUntil().isAfter(now)) {
            throw new BadRequestException("The payment hold has expired. Please book the slot again");
        }
        if (appointment.getAmount() == null || appointment.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Appointment amount must be greater than zero");
        }

        Payment existingPayment = paymentRepository.findByAppointmentId(appointmentId).orElse(null);
        if (existingPayment != null) {
            if (existingPayment.getStatus() == PaymentStatus.SUCCESS) {
                throw new BadRequestException("Payment for this appointment is already completed");
            }
            if (existingPayment.getRazorpayOrderId() != null
                    && !existingPayment.getRazorpayOrderId().startsWith("CLINIC-")
                    && existingPayment.getStatus() == PaymentStatus.PENDING) {
                return PaymentOrderResponse.from(existingPayment, razorpayKeyId);
            }
            if (existingPayment.getRazorpayOrderId() != null
                    && existingPayment.getRazorpayOrderId().startsWith("CLINIC-")) {
                throw new BadRequestException("This appointment is already set to pay at clinic");
            }
        }
        if (razorpayKeyId.isBlank() || razorpayKeySecret.isBlank()) {
            throw new BadRequestException("Razorpay payment configuration is not available");
        }

        long amountInPaise;
        try {
            amountInPaise = appointment.getAmount().setScale(2, RoundingMode.UNNECESSARY)
                    .movePointRight(2).longValueExact();
        } catch (ArithmeticException ex) {
            throw new BadRequestException("Appointment amount must be a valid INR amount");
        }

        try {
            RazorpayClient razorpayClient = new RazorpayClient(razorpayKeyId, razorpayKeySecret);
            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount", amountInPaise);
            orderRequest.put("currency", "INR");
            orderRequest.put("receipt", appointment.getReferenceNo());
            orderRequest.put("partial_payment", false);
            Order order = razorpayClient.orders.create(orderRequest);
            Object orderIdValue = order.get("id");
            String orderId = orderIdValue == null ? null : orderIdValue.toString();
            if (orderId == null || orderId.isBlank()) {
                throw new BadRequestException("Razorpay did not return an order ID");
            }

            Payment payment = existingPayment != null ? existingPayment
                    : Payment.builder().appointment(appointment).build();
            payment.setRazorpayOrderId(orderId);
            payment.setAmount(appointment.getAmount());
            payment.setCurrency("INR");
            payment.setStatus(PaymentStatus.PENDING);
            payment = paymentRepository.save(payment);
            return PaymentOrderResponse.from(payment, razorpayKeyId);
        } catch (RazorpayException ex) {
            throw new BadRequestException("Unable to create Razorpay order");
        }
    }

    @Transactional
    public PaymentOrderResponse verifyPayment(UserPrincipal principal, VerifyPaymentRequest request) {
        Payment paymentLookup = paymentRepository.findByRazorpayOrderId(request.razorpayOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment order not found"));
        Appointment appointment = appointmentRepository.findByIdForUpdate(paymentLookup.getAppointment().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        Payment payment = paymentRepository.findByRazorpayOrderIdForUpdate(request.razorpayOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment order not found"));
        ensurePatientOwnsAppointment(principal, appointment);

        if (!payment.getAppointment().getId().equals(appointment.getId())) {
            throw new BadRequestException("Payment order does not match the appointment");
        }
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            if (!request.razorpayPaymentId().equals(payment.getRazorpayPaymentId())) {
                throw new BadRequestException("This payment order has already been completed");
            }
            return PaymentOrderResponse.from(payment, razorpayKeyId);
        }
        if (payment.getStatus() != PaymentStatus.PENDING
                || appointment.getStatus() != AppointmentStatus.PENDING_PAYMENT) {
            throw new BadRequestException("This payment is not pending");
        }
        if (appointment.getSlot().getStatus() != SlotStatus.HELD
                || appointment.getSlot().getHeldUntil() == null
                || !appointment.getSlot().getHeldUntil().isAfter(LocalDateTime.now())) {
            throw new BadRequestException("The appointment hold has expired. Contact the clinic before retrying payment");
        }
        if (razorpayKeySecret.isBlank()) {
            throw new BadRequestException("Razorpay payment verification is not configured");
        }

        String expectedSignature = generateSignature(
                request.razorpayOrderId() + "|" + request.razorpayPaymentId()
        );
        boolean valid = MessageDigest.isEqual(
                expectedSignature.getBytes(StandardCharsets.US_ASCII),
                request.razorpaySignature().getBytes(StandardCharsets.US_ASCII)
        );
        if (!valid) {
            throw new BadRequestException("Razorpay payment signature is invalid");
        }

        // A valid Checkout signature authenticates the callback, but the server must
        // also confirm that Razorpay has captured the expected amount for this order.
        try {
            RazorpayClient razorpayClient = new RazorpayClient(razorpayKeyId, razorpayKeySecret);
            com.razorpay.Payment razorpayPayment = razorpayClient.payments.fetch(request.razorpayPaymentId());
            Object fetchedOrderId = razorpayPayment.get("order_id");
            Object fetchedAmount = razorpayPayment.get("amount");
            Object fetchedCurrency = razorpayPayment.get("currency");
            Object fetchedStatus = razorpayPayment.get("status");
            long expectedAmount = payment.getAmount().setScale(2, RoundingMode.UNNECESSARY)
                    .movePointRight(2).longValueExact();

            if (fetchedOrderId == null || !payment.getRazorpayOrderId().equals(fetchedOrderId.toString())
                    || fetchedAmount == null || Long.parseLong(fetchedAmount.toString()) != expectedAmount
                    || fetchedCurrency == null || !"INR".equalsIgnoreCase(fetchedCurrency.toString())) {
                throw new BadRequestException("Razorpay payment details do not match this appointment");
            }
            if (fetchedStatus == null || !"captured".equalsIgnoreCase(fetchedStatus.toString())) {
                throw new BadRequestException("Razorpay has not captured this payment yet");
            }
        } catch (RazorpayException ex) {
            throw new BadRequestException("Unable to confirm payment status with Razorpay");
        } catch (ArithmeticException | NumberFormatException ex) {
            throw new BadRequestException("Razorpay returned an invalid payment amount");
        }

        payment.setRazorpayPaymentId(request.razorpayPaymentId());
        payment.setRazorpaySignature(request.razorpaySignature());
        payment.setStatus(PaymentStatus.SUCCESS);
        paymentRepository.save(payment);

        appointment.setStatus(AppointmentStatus.CONFIRMED);
        appointment.getSlot().setStatus(SlotStatus.BOOKED);
        appointment.getSlot().setHeldUntil(null);
        timeSlotRepository.save(appointment.getSlot());
        appointmentRepository.save(appointment);
        return PaymentOrderResponse.from(payment, razorpayKeyId);
    }

    private String generateSignature(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(razorpayKeySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new BadRequestException("Unable to verify payment signature");
        }
    }

    private void ensurePatientOwnsAppointment(UserPrincipal principal, Appointment appointment) {
        boolean patientRole = principal.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_PATIENT".equals(authority.getAuthority()));
        if (!patientRole || !appointment.getPatient().getUser().getId().equals(principal.getId())) {
            throw new BadRequestException("You are not authorized to pay for this appointment");
        }
    }
}