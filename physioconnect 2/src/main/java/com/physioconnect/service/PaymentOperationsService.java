package com.physioconnect.service;

import com.razorpay.Refund;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.physioconnect.dto.AdminPaymentResponse;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class PaymentOperationsService {
    private final AppointmentRepository appointmentRepository;
    private final PaymentRepository paymentRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final String razorpayKeyId;
    private final String razorpayKeySecret;

    public PaymentOperationsService(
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
    public AdminPaymentResponse payAtClinic(UserPrincipal principal, Long appointmentId) {
        Appointment appointment = appointmentRepository.findByIdForUpdate(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        boolean patient = principal.getAuthorities().stream()
                .anyMatch(a -> "ROLE_PATIENT".equals(a.getAuthority()));
        if (!patient || !appointment.getPatient().getUser().getId().equals(principal.getId())) {
            throw new BadRequestException("You are not authorized to pay for this appointment");
        }
        if (appointment.getStatus() != AppointmentStatus.PENDING_PAYMENT) {
            throw new BadRequestException("Only pending-payment appointments can use pay-at-clinic");
        }
        LocalDateTime now = LocalDateTime.now();
        if (appointment.getSlot().getStatus() != SlotStatus.HELD
                || appointment.getSlot().getHeldUntil() == null
                || !appointment.getSlot().getHeldUntil().isAfter(now)) {
            throw new BadRequestException("The booking hold has expired. Please book the slot again");
        }

        Payment payment = paymentRepository.findByAppointmentId(appointmentId).orElse(null);
        if (payment != null) {
            if (payment.getStatus() == PaymentStatus.SUCCESS) {
                throw new BadRequestException("This appointment is already paid");
            }
            if (payment.getRazorpayOrderId() == null
                    || !payment.getRazorpayOrderId().startsWith("CLINIC-")) {
                throw new BadRequestException("A Razorpay payment order already exists for this appointment");
            }
        } else {
            payment = Payment.builder().appointment(appointment).build();
        }

        payment.setRazorpayOrderId("CLINIC-" + UUID.randomUUID());
        payment.setAmount(appointment.getAmount());
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.PENDING);
        payment = paymentRepository.save(payment);

        appointment.setStatus(AppointmentStatus.CONFIRMED);
        appointment.getSlot().setStatus(SlotStatus.BOOKED);
        appointment.getSlot().setHeldUntil(null);
        timeSlotRepository.save(appointment.getSlot());
        appointmentRepository.save(appointment);
        return AdminPaymentResponse.from(payment);
    }

    @Transactional(readOnly = true)
    public Page<AdminPaymentResponse> getAdminPayments(String status, Pageable pageable) {
        Page<Payment> payments;
        if (status == null || status.isBlank()) {
            payments = paymentRepository.findAll(pageable);
        } else {
            PaymentStatus parsed;
            try {
                parsed = PaymentStatus.valueOf(status.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new BadRequestException("Invalid payment status filter");
            }
            payments = paymentRepository.findByStatus(parsed, pageable);
        }
        return payments.map(AdminPaymentResponse::from);
    }

    @Transactional
    public AdminPaymentResponse settlePayAtClinic(Long paymentId) {
        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        if (payment.getRazorpayOrderId() == null
                || !payment.getRazorpayOrderId().startsWith("CLINIC-")) {
            throw new BadRequestException("Only pay-at-clinic payments can be settled here");
        }
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new BadRequestException("Only pending clinic payments can be settled");
        }
        if (payment.getAppointment().getStatus() != AppointmentStatus.COMPLETED) {
            throw new BadRequestException("Clinic payment can only be settled after the appointment is completed");
        }
        payment.setStatus(PaymentStatus.SUCCESS);
        return AdminPaymentResponse.from(paymentRepository.save(payment));
    }

    @Transactional
    public AdminPaymentResponse refundOnlinePayment(Long paymentId) {
        Payment initial = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        Appointment appointment = appointmentRepository.findByIdForUpdate(initial.getAppointment().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));

        if (payment.getRazorpayOrderId() == null || payment.getRazorpayOrderId().startsWith("CLINIC-")) {
            throw new BadRequestException("Only online Razorpay payments can be refunded here");
        }
        if (appointment.getStatus() != AppointmentStatus.CANCELLED) {
            throw new BadRequestException("Only cancelled appointments are eligible for a refund");
        }
        if (payment.getStatus() == PaymentStatus.REFUNDED) {
            return AdminPaymentResponse.from(payment);
        }
        if (payment.getStatus() != PaymentStatus.SUCCESS || payment.getRazorpayPaymentId() == null) {
            throw new BadRequestException("Only successful online payments can be refunded");
        }
        if (razorpayKeyId.isBlank() || razorpayKeySecret.isBlank()) {
            throw new BadRequestException("Razorpay refund configuration is not available");
        }

        try {
            RazorpayClient client = new RazorpayClient(razorpayKeyId, razorpayKeySecret);
            Refund refund;
            if (payment.getRefundId() != null && !"failed".equalsIgnoreCase(payment.getRefundStatus())) {
                refund = client.payments.fetchRefund(payment.getRazorpayPaymentId(), payment.getRefundId());
            } else {
                long amountPaise = payment.getAmount().setScale(2, RoundingMode.UNNECESSARY)
                        .movePointRight(2).longValueExact();
                JSONObject request = new JSONObject();
                request.put("amount", amountPaise);
                request.put("speed", "normal");
                request.put("receipt", "PHY-REFUND-" + payment.getId());
                refund = client.payments.refund(payment.getRazorpayPaymentId(), request);
            }

            Object refundIdValue = refund.get("id");
            Object refundStatusValue = refund.get("status");
            String refundId = refundIdValue == null ? null : refundIdValue.toString();
            String refundStatus = refundStatusValue == null ? "created" : refundStatusValue.toString();
            if (refundId == null || refundId.isBlank()) {
                throw new BadRequestException("Razorpay did not return a refund reference");
            }
            payment.setRefundId(refundId);
            payment.setRefundStatus(refundStatus);
            if ("processed".equalsIgnoreCase(refundStatus)) {
                payment.setStatus(PaymentStatus.REFUNDED);
            }
            return AdminPaymentResponse.from(paymentRepository.save(payment));
        } catch (RazorpayException ex) {
            throw new BadRequestException("Razorpay could not process the refund request. Check the Razorpay dashboard before retrying.");
        } catch (ArithmeticException ex) {
            throw new BadRequestException("Payment amount cannot be represented in paise");
        }
    }
}