package com.physioconnect.service;

import com.physioconnect.dto.AdminAnalyticsResponse;
import com.physioconnect.entity.enums.AppointmentStatus;
import com.physioconnect.entity.enums.PaymentStatus;
import com.physioconnect.repository.AppointmentRepository;
import com.physioconnect.repository.DoctorRepository;
import com.physioconnect.repository.LocationRepository;
import com.physioconnect.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;

@Service
public class AdminAnalyticsService {
    private final AppointmentRepository appointments;
    private final PaymentRepository payments;
    private final DoctorRepository doctors;
    private final LocationRepository locations;
    public AdminAnalyticsService(AppointmentRepository appointments, PaymentRepository payments,
            DoctorRepository doctors, LocationRepository locations) {
        this.appointments=appointments; this.payments=payments; this.doctors=doctors; this.locations=locations;
    }
    @Transactional(readOnly = true)
    public AdminAnalyticsResponse getOverview() {
        return new AdminAnalyticsResponse(
                appointments.count(),
                appointments.countByStatus(AppointmentStatus.CONFIRMED),
                appointments.countByStatus(AppointmentStatus.COMPLETED),
                appointments.countByStatus(AppointmentStatus.CANCELLED),
                appointments.countByStatus(AppointmentStatus.NO_SHOW),
                doctors.countByIsApprovedTrue(),
                locations.countByIsActiveTrue(),
                payments.count(),
                payments.sumSuccessfulPayments() == null ? BigDecimal.ZERO : payments.sumSuccessfulPayments()
        );
    }
}
