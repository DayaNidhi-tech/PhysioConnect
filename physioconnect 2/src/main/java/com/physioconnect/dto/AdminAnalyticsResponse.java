package com.physioconnect.dto;

import java.math.BigDecimal;
import java.util.List;

public record AdminAnalyticsResponse(
        long totalAppointments, long confirmedAppointments, long completedAppointments,
        long cancelledAppointments, long noShowAppointments, long activeDoctors,
        long activeLocations, long totalPayments, BigDecimal successfulRevenue,
        List<DoctorPerformanceResponse> doctorPerformance,
        List<LocationPerformanceResponse> locationPerformance
) {}
