package com.physioconnect.dto;

import com.physioconnect.entity.Review;
import java.time.LocalDateTime;

public record ReviewResponse(
        Long reviewId, Long appointmentId, Long doctorId, String doctorName,
        String patientName, Integer rating, String comment, Boolean visible, LocalDateTime createdAt
) {
    public static ReviewResponse from(Review r) {
        return new ReviewResponse(r.getId(), r.getAppointment().getId(), r.getDoctor().getId(),
                r.getDoctor().getUser().getFullName(), r.getPatient().getUser().getFullName(),
                r.getRating(), r.getComment(), r.getIsVisible(), r.getCreatedAt());
    }
}
