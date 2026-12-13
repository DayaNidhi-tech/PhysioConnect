package com.physioconnect.service;

import com.physioconnect.entity.Appointment;
import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.io.ByteArrayOutputStream;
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
    @Transactional(readOnly = true)
    public byte[] appointmentsPdf(LocalDate from, LocalDate to) {
        validateRange(from,to);
        List<Appointment> rows=appointments.findBySlot_SlotDateBetween(from,to);
        return buildPdf("Appointment Report",new String[]{"Reference","Patient","Doctor","Service","Date","Time","Location","Status","Amount"},
                rows.stream().map(a -> new String[]{a.getReferenceNo(),a.getPatient().getUser().getFullName(),
                        a.getDoctor().getUser().getFullName(),a.getService().getName(),a.getSlot().getSlotDate().toString(),
                        a.getSlot().getStartTime().toString(),a.getLocation().getName(),a.getStatus().name(),a.getAmount().toString()}).toList());
    }

    @Transactional(readOnly = true)
    public byte[] paymentsPdf(LocalDate from, LocalDate to) {
        validateRange(from,to);
        List<Payment> rows=payments.findByCreatedAtBetween(from.atStartOfDay(),to.plusDays(1).atStartOfDay());
        return buildPdf("Payment Report",new String[]{"Appointment","Patient","Doctor","Amount","Method","Status","Created"},
                rows.stream().map(p -> new String[]{p.getAppointment().getReferenceNo(),
                        p.getAppointment().getPatient().getUser().getFullName(),
                        p.getAppointment().getDoctor().getUser().getFullName(),p.getAmount().toString(),
                        p.getPaymentMethod().name(),p.getStatus().name(),p.getCreatedAt().toString()}).toList());
    }

    private byte[] buildPdf(String title,String[] headers,List<String[]> rows) {
        try(ByteArrayOutputStream output=new ByteArrayOutputStream()) {
            Document document=new Document(com.lowagie.text.PageSize.A4.rotate());
            PdfWriter.getInstance(document,output);
            document.open();
            document.add(new Paragraph("PhysioConnect"));
            document.add(new Paragraph(title));
            PdfPTable table=new PdfPTable(headers.length);
            table.setWidthPercentage(100);
            for(String header:headers) table.addCell(new Phrase(header));
            for(String[] row:rows) for(String value:row) table.addCell(new Phrase(value==null?"":value));
            document.add(table);
            document.close();
            return output.toByteArray();
        } catch(Exception ex) {
            throw new BadRequestException("Unable to generate PDF report");
        }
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
