package com.physioconnect.dto;

import java.math.BigDecimal;

public record AdminAnalyticsResponse(
        long totalAppointments, long confirmedAppointments, long completedAppointments,
        long cancelledAppointments, long noShowAppointments, long activeDoctors,
        long activeLocations, long totalPayments, BigDecimal successfulRevenue
) {}
