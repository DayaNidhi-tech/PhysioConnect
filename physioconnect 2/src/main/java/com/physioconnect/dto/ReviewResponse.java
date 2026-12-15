package com.physioconnect.dto;

import com.physioconnect.entity.Review;
import java.time.LocalDateTime;

public record ReviewResponse(
        Long reviewId,
        Long appointmentId,
        Long doctorId,
        Integer rating,
        String comment,
        LocalDateTime createdAt
) {
    public static ReviewResponse from(Review review) {
        return new ReviewResponse(
                review.getId(),
                review.getAppointment().getId(),
                review.getDoctor().getId(),
                review.getRating(),
                review.getComment(),
                review.getCreatedAt()
        );
    }
}