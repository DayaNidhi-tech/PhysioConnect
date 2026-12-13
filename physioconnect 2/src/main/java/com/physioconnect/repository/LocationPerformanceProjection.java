package com.physioconnect.repository;

public interface LocationPerformanceProjection {
    Long getLocationId();
    String getLocationName();
    String getCity();
    Long getTotalAppointments();
    Long getCompletedAppointments();
}
