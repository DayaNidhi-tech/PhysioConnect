package com.physioconnect.dto;
public record DoctorPerformanceResponse(Long doctorId,String doctorName,Long totalAppointments,Long completedAppointments) {}
