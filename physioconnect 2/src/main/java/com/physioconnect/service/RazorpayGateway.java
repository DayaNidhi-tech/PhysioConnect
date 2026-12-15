package com.physioconnect.service;

import com.razorpay.RazorpayException;

public interface RazorpayGateway {
    String createOrder(String keyId, String keySecret, long amountPaise, String receipt) throws RazorpayException;

    PaymentDetails fetchPayment(String keyId, String keySecret, String paymentId) throws RazorpayException;

    record PaymentDetails(String orderId, Long amount, String currency, String status) {}
}