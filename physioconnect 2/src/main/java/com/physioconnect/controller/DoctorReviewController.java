package com.physioconnect.controller;

import com.physioconnect.dto.ApiResponse;
import com.physioconnect.dto.ReviewResponse;
import com.physioconnect.service.ReviewService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/doctors/{doctorId}/reviews")
public class DoctorReviewController {
    private final ReviewService reviewService;
    public DoctorReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }
    @GetMapping
    public ResponseEntity<ApiResponse<Page<ReviewResponse>>> getDoctorReviews(
            @PathVariable Long doctorId,
            Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.getDoctorReviews(doctorId, pageable)));
    }
}