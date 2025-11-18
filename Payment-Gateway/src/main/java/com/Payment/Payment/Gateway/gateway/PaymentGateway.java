package com.Payment.Payment.Gateway.gateway;

import com.Payment.Payment.Gateway.dto.PaymentRequest;
import com.Payment.Payment.Gateway.dto.PaymentResponse;
import com.Payment.Payment.Gateway.dto.RefundRequest;
import com.Payment.Payment.Gateway.dto.RefundResponse;
import com.Payment.Payment.Gateway.Entity.Payment;

public interface PaymentGateway {

    PaymentResponse processPayment(PaymentRequest request, Payment payment) throws Exception;

    PaymentResponse verifyPayment(String gatewayTransactionId) throws Exception;

    RefundResponse processRefund(RefundRequest request, Payment payment) throws Exception;

    String getGatewayName();
}