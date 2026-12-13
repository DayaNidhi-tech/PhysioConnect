package com.physioconnect.controller;

import com.physioconnect.dto.*;
import com.physioconnect.security.UserPrincipal;
import com.physioconnect.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ReviewController {
    private final ReviewService reviewService;
    public ReviewController(ReviewService reviewService) { this.reviewService = reviewService; }

    @PostMapping("/reviews") @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<ApiResponse<ReviewResponse>> create(
            @AuthenticationPrincipal UserPrincipal principal, @Valid @RequestBody CreateReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(reviewService.create(principal, request)));
    }

    @GetMapping("/doctors/{doctorId}/reviews")
    public ResponseEntity<ApiResponse<Page<ReviewResponse>>> doctorReviews(@PathVariable Long doctorId, Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.getDoctorReviews(doctorId, pageable)));
    }

    @GetMapping("/doctors/me/reviews")
    @PreAuthorize("hasRole('DOCTOR')")
    public ResponseEntity<ApiResponse<Page<ReviewResponse>>> myReviews(
            @AuthenticationPrincipal UserPrincipal principal, Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.getMyReviews(principal, pageable)));
    }

    @GetMapping("/admin/reviews") @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<ReviewResponse>>> adminReviews(Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.getAdminReviews(pageable)));
    }

    @PatchMapping("/admin/reviews/{reviewId}/visibility") @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ReviewResponse>> visibility(
            @PathVariable Long reviewId, @RequestBody ReviewVisibilityRequest request) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.setVisibility(reviewId, request.visible())));
    }

    public record ReviewVisibilityRequest(boolean visible) {}
}
