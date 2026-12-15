package com.physioconnect.service;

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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class PaymentOperationsService {
    private final AppointmentRepository appointmentRepository;
    private final PaymentRepository paymentRepository;
    private final TimeSlotRepository timeSlotRepository;

    public PaymentOperationsService(
            AppointmentRepository appointmentRepository,
            PaymentRepository paymentRepository,
            TimeSlotRepository timeSlotRepository
    ) {
        this.appointmentRepository = appointmentRepository;
        this.paymentRepository = paymentRepository;
        this.timeSlotRepository = timeSlotRepository;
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
        if (payment.getAppointment().getStatus() != AppointmentStatus.CONFIRMED
                && payment.getAppointment().getStatus() != AppointmentStatus.COMPLETED) {
            throw new BadRequestException("The appointment must be confirmed before payment settlement");
        }

        payment.setStatus(PaymentStatus.SUCCESS);
        return AdminPaymentResponse.from(paymentRepository.save(payment));
    }
}