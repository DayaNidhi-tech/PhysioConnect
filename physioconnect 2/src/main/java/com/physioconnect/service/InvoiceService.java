package com.physioconnect.service;

import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.physioconnect.entity.Payment;
import com.physioconnect.entity.enums.PaymentStatus;
import com.physioconnect.exception.BadRequestException;
import com.physioconnect.exception.ResourceNotFoundException;
import com.physioconnect.repository.PaymentRepository;
import com.physioconnect.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.io.ByteArrayOutputStream;

@Service
public class InvoiceService {
    private final PaymentRepository paymentRepository;
    public InvoiceService(PaymentRepository paymentRepository) { this.paymentRepository=paymentRepository; }

    @Transactional(readOnly = true)
    public byte[] generate(Long paymentId, UserPrincipal principal) {
        Payment payment=paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        boolean admin=principal.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if(!admin && !payment.getAppointment().getPatient().getUser().getId().equals(principal.getId()))
            throw new BadRequestException("You are not authorized to download this invoice");
        if(payment.getStatus()!=PaymentStatus.SUCCESS)
            throw new BadRequestException("An invoice is available only for successful payments");
        try(ByteArrayOutputStream output=new ByteArrayOutputStream()) {
            Document document=new Document();
            PdfWriter.getInstance(document,output);
            document.open();
            document.add(new Paragraph("PhysioConnect", new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA,20,com.lowagie.text.Font.BOLD)));
            document.add(new Paragraph("Payment Invoice"));
            document.add(new Paragraph("Invoice / Payment ID: "+payment.getId()));
            document.add(new Paragraph("Appointment reference: "+payment.getAppointment().getReferenceNo()));
            document.add(new Paragraph("Date: "+payment.getCreatedAt()));
            document.add(new Paragraph(" "));
            PdfPTable table=new PdfPTable(2);
            table.setWidthPercentage(100);
            table.addCell(new Phrase("Patient")); table.addCell(new Phrase(payment.getAppointment().getPatient().getUser().getFullName()));
            table.addCell(new Phrase("Doctor")); table.addCell(new Phrase(payment.getAppointment().getDoctor().getUser().getFullName()));
            table.addCell(new Phrase("Service")); table.addCell(new Phrase(payment.getAppointment().getService().getName()));
            table.addCell(new Phrase("Location")); table.addCell(new Phrase(payment.getAppointment().getLocation().getName()));
            table.addCell(new Phrase("Appointment date")); table.addCell(new Phrase(payment.getAppointment().getSlot().getSlotDate().toString()));
            table.addCell(new Phrase("Payment method")); table.addCell(new Phrase(payment.getPaymentMethod().name()));
            table.addCell(new Phrase("Payment status")); table.addCell(new Phrase(payment.getStatus().name()));
            table.addCell(new Phrase("Amount paid")); table.addCell(new Phrase(payment.getCurrency()+" "+payment.getAmount()));
            document.add(table);
            document.add(new Paragraph(" "));
            document.add(new Paragraph("Thank you for choosing PhysioConnect."));
            document.close();
            return output.toByteArray();
        } catch(Exception ex) {
            throw new BadRequestException("Unable to generate invoice PDF");
        }
    }
}
