package com.physioconnect.service;

import com.physioconnect.repository.AppointmentRepository;
import com.physioconnect.repository.PaymentRepository;
import com.physioconnect.repository.ReviewRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class AnalyticsAndReportsIntegrationTest {
    @Autowired private AdminAnalyticsService analyticsService;
    @Autowired private AdminReportService reportService;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private ReviewRepository reviewRepository;

    @Test
    void analyticsAndReportsExecuteAgainstMigratedSchema() {
        assertNotNull(analyticsService.getOverview());
        assertNotNull(appointmentRepository.getDoctorPerformance());
        assertNotNull(appointmentRepository.getLocationPerformance());
        assertNotNull(appointmentRepository.searchAdminAppointments(
                null,null,null,null,null,null,PageRequest.of(0,10)));
        assertNotNull(paymentRepository.searchAdminPayments(
                null,null,null,null,null,null,PageRequest.of(0,10)));
        assertNotNull(paymentRepository.sumDoctorSuccessfulPayments(1L));
        assertNotNull(reviewRepository.calculateVisibleAverage(1L));

        LocalDate today=LocalDate.now();
        assertTrue(reportService.appointmentsCsv(today,today).startsWith("Appointment ID"));
        assertTrue(reportService.paymentsCsv(today,today).startsWith("Payment ID"));
        byte[] appointmentPdf=reportService.appointmentsPdf(today,today);
        byte[] paymentPdf=reportService.paymentsPdf(today,today);
        assertTrue(new String(appointmentPdf,0,4).startsWith("%PDF"));
        assertTrue(new String(paymentPdf,0,4).startsWith("%PDF"));
    }
}
