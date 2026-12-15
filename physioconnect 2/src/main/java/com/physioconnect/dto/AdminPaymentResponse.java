package com.physioconnect.dto;

import com.physioconnect.entity.Payment;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record AdminPaymentResponse(
        Long paymentId, Long appointmentId, String appointmentReferenceNo,
        Long patientId, String patientName, String patientPhone, String doctorName,
        String locationName, String serviceName, LocalDate appointmentDate,
        LocalTime appointmentStartTime, BigDecimal amount, String currency,
        String paymentMethod, String paymentStatus, String appointmentStatus,
        String razorpayOrderId, String razorpayPaymentId, String refundId,
        String refundStatus, LocalDateTime createdAt
) {
    public static AdminPaymentResponse from(Payment payment) {
        var appointment = payment.getAppointment();
        boolean clinic = payment.getRazorpayOrderId() != null
                && payment.getRazorpayOrderId().startsWith("CLINIC-");
        return new AdminPaymentResponse(
                payment.getId(), appointment.getId(), appointment.getReferenceNo(),
                appointment.getPatient().getId(), appointment.getPatient().getUser().getFullName(),
                appointment.getPatient().getUser().getPhone(), appointment.getDoctor().getUser().getFullName(),
                appointment.getLocation().getName(), appointment.getService().getName(),
                appointment.getSlot().getSlotDate(), appointment.getSlot().getStartTime(),
                payment.getAmount(), payment.getCurrency(), clinic ? "PAY_AT_CLINIC" : "RAZORPAY",
                payment.getStatus().name(), appointment.getStatus().name(),
                clinic ? null : payment.getRazorpayOrderId(), payment.getRazorpayPaymentId(),
                payment.getRefundId(), payment.getRefundStatus(), payment.getCreatedAt()
        );
    }
}