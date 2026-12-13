package com.physioconnect.controller.admin;

import com.physioconnect.service.AdminReportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/admin/reports")
@PreAuthorize("hasRole('ADMIN')")
public class AdminReportController {
    private final AdminReportService service;
    public AdminReportController(AdminReportService service) { this.service=service; }

    @GetMapping(value="/appointments.pdf", produces=MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> appointmentsPdf(@RequestParam LocalDate fromDate,@RequestParam LocalDate toDate) {
        return pdf(service.appointmentsPdf(fromDate,toDate),"appointments-report.pdf");
    }
    @GetMapping(value="/payments.pdf", produces=MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> paymentsPdf(@RequestParam LocalDate fromDate,@RequestParam LocalDate toDate) {
        return pdf(service.paymentsPdf(fromDate,toDate),"payments-report.pdf");
    }

    @GetMapping(value="/appointments.csv", produces="text/csv")
    public ResponseEntity<byte[]> appointments(@RequestParam LocalDate fromDate,@RequestParam LocalDate toDate) {
        return csv(service.appointmentsCsv(fromDate,toDate),"appointments.csv");
    }
    @GetMapping(value="/payments.csv", produces="text/csv")
    public ResponseEntity<byte[]> payments(@RequestParam LocalDate fromDate,@RequestParam LocalDate toDate) {
        return csv(service.paymentsCsv(fromDate,toDate),"payments.csv");
    }
    private ResponseEntity<byte[]> pdf(byte[] content,String filename) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\""+filename+"\"")
                .body(content);
    }
    private ResponseEntity<byte[]> csv(String content,String filename) {
        return ResponseEntity.ok().contentType(new MediaType("text","csv",StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\""+filename+"\"")
                .body(content.getBytes(StandardCharsets.UTF_8));
    }
}
