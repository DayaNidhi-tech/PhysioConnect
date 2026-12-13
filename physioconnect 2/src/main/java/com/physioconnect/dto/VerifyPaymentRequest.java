package com.physioconnect.dto;

import jakarta.validation.constraints.NotBlank;
import com.fasterxml.jackson.annotation.JsonProperty;

public record VerifyPaymentRequest(
        @JsonProperty("razorpay_payment_id") @NotBlank String razorpayPaymentId,
        @JsonProperty("razorpay_order_id") @NotBlank String razorpayOrderId,
        @JsonProperty("razorpay_signature") @NotBlank String razorpaySignature
) {}
