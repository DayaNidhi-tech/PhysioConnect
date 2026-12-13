package com.physioconnect.service;

import com.physioconnect.entity.Appointment;
import com.physioconnect.entity.Payment;
import com.physioconnect.entity.enums.AppointmentStatus;
import com.physioconnect.entity.enums.PaymentStatus;
import com.physioconnect.entity.enums.SlotStatus;
import com.physioconnect.repository.AppointmentRepository;
import com.physioconnect.repository.AppointmentStatusHistoryRepository;
import com.physioconnect.entity.AppointmentStatusHistory;
import com.physioconnect.repository.PaymentRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class AppointmentMaintenanceService {
    private final AppointmentRepository appointments;
    private final PaymentRepository payments;
    private final MailService mailService;
    private final AppointmentStatusHistoryRepository historyRepository;
    public AppointmentMaintenanceService(AppointmentRepository appointments, PaymentRepository payments, MailService mailService, AppointmentStatusHistoryRepository historyRepository) {
        this.appointments=appointments; this.payments=payments; this.mailService=mailService; this.historyRepository=historyRepository;
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void releaseExpiredPaymentHolds() {
        List<Appointment> expired=appointments.findByStatusAndSlot_HeldUntilBefore(AppointmentStatus.PENDING_PAYMENT,LocalDateTime.now());
        for(Appointment a:expired) {
            historyRepository.save(AppointmentStatusHistory.builder()
                    .appointment(a).previousStatus(AppointmentStatus.PENDING_PAYMENT.name())
                    .newStatus(AppointmentStatus.CANCELLED.name()).action("HOLD_EXPIRED")
                    .notes("Payment hold expired automatically").build());
            a.setStatus(AppointmentStatus.CANCELLED);
            a.getSlot().setStatus(SlotStatus.AVAILABLE);
            a.getSlot().setHeldUntil(null);
            payments.findByAppointmentId(a.getId()).ifPresent(p -> {
                if(p.getStatus()==PaymentStatus.PENDING) p.setStatus(PaymentStatus.FAILED);
            });
            mailService.send(a.getPatient().getUser().getEmail(),"Appointment hold expired - PhysioConnect",
                    "Your unpaid appointment hold "+a.getReferenceNo()+" expired. Please book another available slot.");
        }
        if(!expired.isEmpty()) appointments.saveAll(expired);
    }

    @Scheduled(fixedDelay = 3600000)
    @Transactional
    public void sendAppointmentReminders() {
        LocalDate today=LocalDate.now();
        List<Appointment> candidates=appointments.findByStatusAndSlot_SlotDateBetween(
                AppointmentStatus.CONFIRMED,today,today.plusDays(2));
        LocalDateTime now=LocalDateTime.now();
        LocalDateTime windowStart=now.plusHours(23);
        LocalDateTime windowEnd=now.plusHours(25);
        int sent=0;
        for(Appointment a:candidates) {
            LocalDateTime scheduled=LocalDateTime.of(a.getSlot().getSlotDate(),a.getSlot().getStartTime());
            if(a.getReminderSentAt()==null && !scheduled.isBefore(windowStart) && scheduled.isBefore(windowEnd)) {
                a.setReminderSentAt(now);
                mailService.send(a.getPatient().getUser().getEmail(),"Appointment reminder - PhysioConnect",
                        "Reminder: your appointment "+a.getReferenceNo()+" is scheduled for "+scheduled
                                +" at "+a.getLocation().getName()+".");
                sent++;
            }
        }
        if(sent>0) appointments.saveAll(candidates);
    }
}
