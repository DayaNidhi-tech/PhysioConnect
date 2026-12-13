package com.physioconnect.controller;

import com.physioconnect.dto.*;
import com.physioconnect.security.UserPrincipal;
import com.physioconnect.service.PaymentService;
import com.physioconnect.service.InvoiceService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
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
    private final InvoiceService invoiceService;
    public PaymentController(PaymentService paymentService, InvoiceService invoiceService) { this.paymentService = paymentService; this.invoiceService = invoiceService; }

    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(
            @RequestBody String payload,
            @RequestHeader("X-Razorpay-Signature") String signature
    ) {
        paymentService.handleWebhook(payload, signature);
        return ResponseEntity.ok().build();
    }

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

    @GetMapping("/doctor/me") @PreAuthorize("hasRole('DOCTOR')")
    public ResponseEntity<ApiResponse<Page<PaymentResponse>>> doctorPayments(
            @AuthenticationPrincipal UserPrincipal principal, Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getDoctorPayments(principal, pageable)));
    }

    @GetMapping("/doctor/me/earnings") @PreAuthorize("hasRole('DOCTOR')")
    public ResponseEntity<ApiResponse<DoctorEarningsResponse>> doctorEarnings(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getDoctorEarnings(principal)));
    }

    @GetMapping("/admin/search") @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<PaymentResponse>>> adminSearch(
            @RequestParam(required=false) String status, @RequestParam(required=false) String method,
            @RequestParam(required=false) LocalDate fromDate, @RequestParam(required=false) LocalDate toDate,
            @RequestParam(required=false) Long doctorId, @RequestParam(required=false) Long locationId,
            Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.searchAdminPayments(status, method, fromDate, toDate, doctorId, locationId, pageable)));
    }

    @PostMapping("/admin/{id}/refund")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PaymentResponse>> refund(@PathVariable Long id,
            @RequestBody(required = false) RefundRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.refundPayment(id, request == null ? null : request.reason())));
    }
    public record RefundRequest(String reason) {}

    @PatchMapping("/admin/{id}/settle") @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PaymentResponse>> settle(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.markPayAtClinicPaid(id)));
    }

    @GetMapping(value = "/{id}/invoice", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> invoice(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        byte[] pdf = invoiceService.generate(id, principal);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=physioconnect-invoice-" + id + ".pdf")
                .body(pdf);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PaymentResponse>> get(
            @AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getPayment(principal, id)));
    }
}
