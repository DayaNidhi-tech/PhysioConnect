package com.physioconnect.dto;

import com.physioconnect.entity.Payment;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentResponse(
        Long paymentId, Long appointmentId, String appointmentReferenceNo,
        String patientName, String doctorName, BigDecimal amount, String currency,
        String status, String appointmentStatus, String paymentMethod, String razorpayOrderId,
        String razorpayPaymentId, String razorpayRefundId, LocalDateTime createdAt
) {
    public static PaymentResponse from(Payment p) {
        return new PaymentResponse(p.getId(), p.getAppointment().getId(),
                p.getAppointment().getReferenceNo(),
                p.getAppointment().getPatient().getUser().getFullName(),
                p.getAppointment().getDoctor().getUser().getFullName(),
                p.getAmount(), p.getCurrency(), p.getStatus().name(), p.getAppointment().getStatus().name(),
                p.getPaymentMethod().name(), p.getRazorpayOrderId(),
                p.getRazorpayPaymentId(), p.getRazorpayRefundId(), p.getCreatedAt());
    }
}
