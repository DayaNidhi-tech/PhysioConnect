package com.physioconnect.service;

import com.physioconnect.entity.Appointment;
import com.physioconnect.entity.Payment;
import com.physioconnect.exception.BadRequestException;
import com.physioconnect.repository.AppointmentRepository;
import com.physioconnect.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;

@Service
public class AdminReportService {
    private final AppointmentRepository appointments;
    private final PaymentRepository payments;
    public AdminReportService(AppointmentRepository appointments, PaymentRepository payments) {
        this.appointments=appointments; this.payments=payments;
    }
    @Transactional(readOnly = true)
    public String appointmentsCsv(LocalDate from, LocalDate to) {
        validateRange(from,to);
        StringBuilder csv=new StringBuilder("Appointment ID,Reference,Patient,Phone,Doctor,Service,Date,Start Time,Location,Status,Amount\n");
        List<Appointment> rows=appointments.findBySlot_SlotDateBetween(from,to);
        for(Appointment a:rows) csv.append(row(a.getId(),a.getReferenceNo(),a.getPatient().getUser().getFullName(),
                a.getPatient().getUser().getPhone(),a.getDoctor().getUser().getFullName(),a.getService().getName(),
                a.getSlot().getSlotDate(),a.getSlot().getStartTime(),a.getLocation().getName(),a.getStatus(),a.getAmount()));
        return csv.toString();
    }
    @Transactional(readOnly = true)
    public String paymentsCsv(LocalDate from, LocalDate to) {
        validateRange(from,to);
        StringBuilder csv=new StringBuilder("Payment ID,Appointment Reference,Patient,Doctor,Amount,Method,Status,Created At\n");
        List<Payment> rows=payments.findByCreatedAtBetween(from.atStartOfDay(),to.plusDays(1).atStartOfDay());
        for(Payment p:rows) csv.append(row(p.getId(),p.getAppointment().getReferenceNo(),
                p.getAppointment().getPatient().getUser().getFullName(),
                p.getAppointment().getDoctor().getUser().getFullName(),p.getAmount(),
                p.getPaymentMethod(),p.getStatus(),p.getCreatedAt()));
        return csv.toString();
    }
    private void validateRange(LocalDate from,LocalDate to) {
        if(from==null||to==null||from.isAfter(to)) throw new BadRequestException("A valid fromDate and toDate are required");
        if(from.plusDays(366).isBefore(to)) throw new BadRequestException("Report date range cannot exceed 366 days");
    }
    private String row(Object... values) {
        StringBuilder line=new StringBuilder();
        for(int i=0;i<values.length;i++) {
            if(i>0) line.append(',');
            String value=values[i]==null?"":values[i].toString();
            if(!value.isEmpty() && "=+-@".indexOf(value.charAt(0))>=0) value="'"+value;
            line.append('"').append(value.replace("\"", "\"\"")).append('"');
        }
        return line.append('\n').toString();
    }
}
