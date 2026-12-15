package com.physioconnect.controller;

import com.physioconnect.dto.ApiResponse;
import com.physioconnect.dto.CreateReviewRequest;
import com.physioconnect.dto.ReviewResponse;
import com.physioconnect.security.UserPrincipal;
import com.physioconnect.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/appointments/{appointmentId}/review")
@PreAuthorize("hasRole('PATIENT')")
public class AppointmentReviewController {
    private final ReviewService reviewService;
    public AppointmentReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }
    @GetMapping
    public ResponseEntity<ApiResponse<ReviewResponse>> getMyReview(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long appointmentId
    ) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.getMyReview(principal, appointmentId)));
    }
    @PostMapping
    public ResponseEntity<ApiResponse<ReviewResponse>> createReview(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long appointmentId,
            @Valid @RequestBody CreateReviewRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.createReview(principal, appointmentId, request)));
    }
}