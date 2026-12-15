package com.physioconnect.dto;

import com.physioconnect.entity.Doctor;
import java.math.BigDecimal;
import java.util.List;

public record DoctorCatalogResponse(
        Long id, String fullName, String specialization, String qualification,
        Integer experienceYears, BigDecimal consultationFee, String bio,
        BigDecimal averageRating, List<Long> locationIds, List<Long> serviceIds
) {
    public static DoctorCatalogResponse from(Doctor doctor) {
        List<Long> locations = doctor.getLocations() == null ? List.of()
                : doctor.getLocations().stream().map(location -> location.getId()).sorted().toList();
        List<Long> services = doctor.getServices() == null ? List.of()
                : doctor.getServices().stream().map(service -> service.getId()).sorted().toList();
        return new DoctorCatalogResponse(
                doctor.getId(), doctor.getUser().getFullName(), doctor.getSpecialization(),
                doctor.getQualification(), doctor.getExperienceYears(), doctor.getConsultationFee(),
                doctor.getBio(), doctor.getAverageRating(), locations, services
        );
    }
}