package com.physioconnect.controller;

import com.physioconnect.dto.AdminPaymentResponse;
import com.physioconnect.dto.ApiResponse;
import com.physioconnect.dto.CreatePaymentOrderRequest;
import com.physioconnect.security.UserPrincipal;
import com.physioconnect.service.PaymentOperationsService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentOperationsController {
    private final PaymentOperationsService paymentOperationsService;
    public PaymentOperationsController(PaymentOperationsService paymentOperationsService) {
        this.paymentOperationsService = paymentOperationsService;
    }
    @PostMapping("/pay-at-clinic")
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<ApiResponse<AdminPaymentResponse>> payAtClinic(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreatePaymentOrderRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success(paymentOperationsService.payAtClinic(principal, request.appointmentId())));
    }
    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<AdminPaymentResponse>>> getAdminPayments(
            @RequestParam(required = false) String status, Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.success(paymentOperationsService.getAdminPayments(status, pageable)));
    }
    @PatchMapping("/admin/{paymentId}/settle")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AdminPaymentResponse>> settlePayAtClinic(@PathVariable Long paymentId) {
        return ResponseEntity.ok(ApiResponse.success(paymentOperationsService.settlePayAtClinic(paymentId)));
    }
    @PatchMapping("/admin/{paymentId}/refund")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AdminPaymentResponse>> refundOnlinePayment(@PathVariable Long paymentId) {
        return ResponseEntity.ok(ApiResponse.success(paymentOperationsService.refundOnlinePayment(paymentId)));
    }
}