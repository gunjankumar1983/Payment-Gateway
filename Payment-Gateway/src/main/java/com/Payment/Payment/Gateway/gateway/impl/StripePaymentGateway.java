package com.Payment.Payment.Gateway.gateway.impl;

import com.Payment.Payment.Gateway.dto.PaymentRequest;
import com.Payment.Payment.Gateway.dto.PaymentResponse;
import com.Payment.Payment.Gateway.dto.RefundRequest;
import com.Payment.Payment.Gateway.dto.RefundResponse;
import com.Payment.Payment.Gateway.Entity.Payment;
import com.Payment.Payment.Gateway.enums.PaymentStatus;
import com.Payment.Payment.Gateway.gateway.PaymentGateway;
import com.stripe.Stripe;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.RefundCreateParams;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
public class StripePaymentGateway implements PaymentGateway {

    @Value("${payment.stripe.api-key}")
    private String apiKey;

    @PostConstruct
    public void init() {
        Stripe.apiKey = apiKey;
    }

    @Override
    public PaymentResponse processPayment(PaymentRequest request, Payment payment) throws Exception {
        log.info("Processing Stripe payment for transaction: {}", payment.getTransactionId());

        try {
            long amountInCents = request.getAmount()
                    .multiply(new BigDecimal("100"))
                    .longValue();

            Map<String, String> metadata = new HashMap<>();
            metadata.put("transaction_id", payment.getTransactionId());
            metadata.put("order_id", payment.getOrderId());
            metadata.put("user_id", payment.getUserId());

            PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                    .setAmount(amountInCents)
                    .setCurrency(request.getCurrency().name().toLowerCase())
                    .setDescription(request.getDescription())
                    .putAllMetadata(metadata)
                    .setReceiptEmail(request.getCustomerEmail())
                    .setAutomaticPaymentMethods(
                            PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                                    .setEnabled(true)
                                    .build()
                    )
                    .build();

            PaymentIntent intent = PaymentIntent.create(params);

            log.info("Stripe PaymentIntent created: {}", intent.getId());

            return PaymentResponse.builder()
                    .id(payment.getId())
                    .transactionId(payment.getTransactionId())
                    .orderId(payment.getOrderId())
                    .userId(payment.getUserId())
                    .amount(payment.getAmount())
                    .currency(payment.getCurrency())
                    .paymentMethod(payment.getPaymentMethod())
                    .status(mapStripeStatus(intent.getStatus()))
                    .paymentGatewayTransactionId(intent.getId())
                    .customerEmail(payment.getCustomerEmail())
                    .createdAt(payment.getCreatedAt())
                    .paymentUrl(intent.getClientSecret())
                    .build();

        } catch (Exception e) {
            log.error("Stripe payment failed: {}", e.getMessage(), e);
            throw new Exception("Stripe payment processing failed: " + e.getMessage(), e);
        }
    }

    @Override
    public PaymentResponse verifyPayment(String gatewayTransactionId) throws Exception {
        log.info("Verifying Stripe payment: {}", gatewayTransactionId);

        try {
            PaymentIntent intent = PaymentIntent.retrieve(gatewayTransactionId);

            return PaymentResponse.builder()
                    .paymentGatewayTransactionId(intent.getId())
                    .status(mapStripeStatus(intent.getStatus()))
                    .amount(new BigDecimal(intent.getAmount()).divide(new BigDecimal("100")))
                    .build();

        } catch (Exception e) {
            log.error("Stripe payment verification failed: {}", e.getMessage(), e);
            throw new Exception("Stripe payment verification failed: " + e.getMessage(), e);
        }
    }

    @Override
    public RefundResponse processRefund(RefundRequest request, Payment payment) throws Exception {
        log.info("Processing Stripe refund for transaction: {}", payment.getTransactionId());

        try {
            RefundCreateParams.Builder paramsBuilder = RefundCreateParams.builder()
                    .setPaymentIntent(payment.getPaymentGatewayTransactionId());

            if (request.getAmount() != null) {
                long refundAmount = request.getAmount()
                        .multiply(new BigDecimal("100"))
                        .longValue();
                paramsBuilder.setAmount(refundAmount);
            }

            if (request.getReason() != null) {
                paramsBuilder.setReason(RefundCreateParams.Reason.REQUESTED_BY_CUSTOMER);
            }

            Refund refund = Refund.create(paramsBuilder.build());

            log.info("Stripe refund created: {}", refund.getId());

            return RefundResponse.builder()
                    .transactionId(payment.getTransactionId())
                    .refundId(refund.getId())
                    .refundAmount(new BigDecimal(refund.getAmount()).divide(new BigDecimal("100")))
                    .status(refund.getStatus())
                    .message("Refund processed successfully")
                    .build();

        } catch (Exception e) {
            log.error("Stripe refund failed: {}", e.getMessage(), e);
            throw new Exception("Stripe refund processing failed: " + e.getMessage(), e);
        }
    }

    @Override
    public String getGatewayName() {
        return "STRIPE";
    }

    private PaymentStatus mapStripeStatus(String stripeStatus) {
        return switch (stripeStatus.toLowerCase()) {
            case "succeeded" -> PaymentStatus.COMPLETED;
            case "processing" -> PaymentStatus.PROCESSING;
            case "requires_payment_method", "requires_confirmation",
                 "requires_action" -> PaymentStatus.PENDING;
            case "canceled" -> PaymentStatus.CANCELLED;
            default -> PaymentStatus.FAILED;
        };
    }
}
