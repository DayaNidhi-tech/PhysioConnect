package com.physioconnect.service;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import org.json.JSONObject;
import org.springframework.stereotype.Component;

@Component
public class RazorpaySdkGateway implements RazorpayGateway {
    @Override
    public String createOrder(String keyId, String keySecret, long amountPaise, String receipt)
            throws RazorpayException {
        RazorpayClient client = new RazorpayClient(keyId, keySecret);
        JSONObject request = new JSONObject();
        request.put("amount", amountPaise);
        request.put("currency", "INR");
        request.put("receipt", receipt);
        request.put("partial_payment", false);
        Order order = client.orders.create(request);
        Object orderId = order.get("id");
        return orderId == null ? null : orderId.toString();
    }

    @Override
    public PaymentDetails fetchPayment(String keyId, String keySecret, String paymentId)
            throws RazorpayException {
        RazorpayClient client = new RazorpayClient(keyId, keySecret);
        com.razorpay.Payment payment = client.payments.fetch(paymentId);
        Object orderId = payment.get("order_id");
        Object amount = payment.get("amount");
        Object currency = payment.get("currency");
        Object status = payment.get("status");
        Long amountValue = amount == null ? null : Long.valueOf(amount.toString());
        return new PaymentDetails(
                orderId == null ? null : orderId.toString(),
                amountValue,
                currency == null ? null : currency.toString(),
                status == null ? null : status.toString()
        );
    }
}