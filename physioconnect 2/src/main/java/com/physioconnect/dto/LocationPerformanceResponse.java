package com.physioconnect.dto;
public record LocationPerformanceResponse(Long locationId,String locationName,String city,Long totalAppointments,Long completedAppointments) {}
