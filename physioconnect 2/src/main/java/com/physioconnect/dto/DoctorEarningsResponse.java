package com.physioconnect.dto;

import java.math.BigDecimal;

public record DoctorEarningsResponse(BigDecimal successfulRevenue, long successfulPayments) {}
