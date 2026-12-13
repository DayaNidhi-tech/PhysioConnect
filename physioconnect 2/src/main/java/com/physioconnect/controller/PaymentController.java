package com.physioconnect.controller;

import com.physioconnect.dto.*;
import com.physioconnect.security.UserPrincipal;
import com.physioconnect.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {
    private final PaymentService paymentService;
    public PaymentController(PaymentService paymentService) { this.paymentService = paymentService; }

    @PostMapping("/create-order") @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<ApiResponse<PaymentOrderResponse>> createOrder(
            @AuthenticationPrincipal UserPrincipal principal, @Valid @RequestBody CreatePaymentOrderRequest request) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.createOrder(principal, request.appointmentId())));
    }

    @PostMapping("/verify") @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<ApiResponse<PaymentResponse>> verify(
            @AuthenticationPrincipal UserPrincipal principal, @Valid @RequestBody VerifyPaymentRequest request) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.verifyPayment(principal, request)));
    }

    @PostMapping("/pay-at-clinic") @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<ApiResponse<PaymentResponse>> payAtClinic(
            @AuthenticationPrincipal UserPrincipal principal, @Valid @RequestBody CreatePaymentOrderRequest request) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.payAtClinic(principal, request.appointmentId())));
    }

    @GetMapping("/me") @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<ApiResponse<Page<PaymentResponse>>> mine(
            @AuthenticationPrincipal UserPrincipal principal, Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getMyPayments(principal, pageable)));
    }

    @GetMapping("/admin/search") @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<PaymentResponse>>> adminSearch(
            @RequestParam(required=false) String status, @RequestParam(required=false) String method,
            @RequestParam(required=false) LocalDate fromDate, @RequestParam(required=false) LocalDate toDate,
            Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.searchAdminPayments(status, method, fromDate, toDate, pageable)));
    }

    @PatchMapping("/admin/{id}/settle") @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PaymentResponse>> settle(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.markPayAtClinicPaid(id)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PaymentResponse>> get(
            @AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getPayment(principal, id)));
    }
}
