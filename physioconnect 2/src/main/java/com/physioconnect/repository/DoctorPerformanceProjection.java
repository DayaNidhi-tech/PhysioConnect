package com.physioconnect.repository;

public interface DoctorPerformanceProjection {
    Long getDoctorId();
    String getDoctorName();
    Long getTotalAppointments();
    Long getCompletedAppointments();
}
