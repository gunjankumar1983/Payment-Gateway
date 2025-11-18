package com.Payment.Payment.Gateway.service;

import com.Payment.Payment.Gateway.dto.PaymentRequest;
import com.Payment.Payment.Gateway.dto.PaymentResponse;
import com.Payment.Payment.Gateway.dto.RefundRequest;
import com.Payment.Payment.Gateway.dto.RefundResponse;
import com.Payment.Payment.Gateway.Entity.Payment;
import com.Payment.Payment.Gateway.enums.PaymentStatus;
import com.Payment.Payment.Gateway.Exception.PaymentNotFoundException;
import com.Payment.Payment.Gateway.gateway.PaymentGateway;
import com.Payment.Payment.Gateway.Repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final List<PaymentGateway> paymentGateways;

    @Transactional
    public PaymentResponse initiatePayment(PaymentRequest request) {
        log.info("Initiating payment for order: {}", request.getOrderId());

        Payment payment = Payment.builder()
                .transactionId(generateTransactionId())
                .orderId(request.getOrderId())
                .userId(request.getUserId())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .paymentMethod(request.getPaymentMethod())
                .status(PaymentStatus.PENDING)
                .description(request.getDescription())
                .customerEmail(request.getCustomerEmail())
                .customerPhone(request.getCustomerPhone())
                .build();

        payment = paymentRepository.save(payment);
        log.info("Payment record created with transaction ID: {}", payment.getTransactionId());

        try {
            PaymentGateway gateway = getPaymentGateway(request.getPaymentMethod().name());

            PaymentResponse response = gateway.processPayment(request, payment);

            payment.setPaymentGatewayTransactionId(response.getPaymentGatewayTransactionId());
            payment.setStatus(response.getStatus());
            paymentRepository.save(payment);

            log.info("Payment initiated successfully: {}", payment.getTransactionId());
            return response;

        } catch (Exception e) {
            log.error("Payment initiation failed: {}", e.getMessage(), e);
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(e.getMessage());
            paymentRepository.save(payment);

            throw new RuntimeException("Payment initiation failed: " + e.getMessage(), e);
        }
    }

    @Transactional
    public PaymentResponse verifyPayment(String transactionId) {
        log.info("Verifying payment: {}", transactionId);

        Payment payment = paymentRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found: " + transactionId));

        try {
            PaymentGateway gateway = getPaymentGateway(payment.getPaymentMethod().name());
            PaymentResponse response = gateway.verifyPayment(payment.getPaymentGatewayTransactionId());

            payment.setStatus(response.getStatus());
            if (response.getStatus() == PaymentStatus.COMPLETED) {
                payment.setCompletedAt(LocalDateTime.now());
            }
            paymentRepository.save(payment);

            return mapToResponse(payment);

        } catch (Exception e) {
            log.error("Payment verification failed: {}", e.getMessage(), e);
            throw new RuntimeException("Payment verification failed: " + e.getMessage(), e);
        }
    }

    @Transactional
    public RefundResponse refundPayment(RefundRequest request) {
        log.info("Processing refund for transaction: {}", request.getTransactionId());

        Payment payment = paymentRepository.findByTransactionId(request.getTransactionId())
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found: " + request.getTransactionId()));

        if (payment.getStatus() != PaymentStatus.COMPLETED) {
            throw new IllegalStateException("Only completed payments can be refunded");
        }

        try {
            PaymentGateway gateway = getPaymentGateway(payment.getPaymentMethod().name());
            RefundResponse response = gateway.processRefund(request, payment);

            payment.setStatus(PaymentStatus.REFUNDED);
            paymentRepository.save(payment);

            log.info("Refund processed successfully for transaction: {}", request.getTransactionId());
            return response;

        } catch (Exception e) {
            log.error("Refund processing failed: {}", e.getMessage(), e);
            throw new RuntimeException("Refund processing failed: " + e.getMessage(), e);
        }
    }

    public PaymentResponse getPaymentByTransactionId(String transactionId) {
        Payment payment = paymentRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found: " + transactionId));
        return mapToResponse(payment);
    }

    public PaymentResponse getPaymentByOrderId(String orderId) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found for order: " + orderId));
        return mapToResponse(payment);
    }

    public List<PaymentResponse> getPaymentsByUserId(String userId) {
        return paymentRepository.findByUserId(userId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public List<PaymentResponse> getPaymentsByStatus(PaymentStatus status) {
        return paymentRepository.findByStatus(status).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private PaymentGateway getPaymentGateway(String gatewayName) {
        return paymentGateways.stream()
                .filter(gateway -> gateway.getGatewayName().equalsIgnoreCase(gatewayName))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Payment gateway not supported: " + gatewayName));
    }

    private String generateTransactionId() {
        return "TXN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
    }

    private PaymentResponse mapToResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .transactionId(payment.getTransactionId())
                .orderId(payment.getOrderId())
                .userId(payment.getUserId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .paymentMethod(payment.getPaymentMethod())
                .status(payment.getStatus())
                .paymentGatewayTransactionId(payment.getPaymentGatewayTransactionId())
                .description(payment.getDescription())
                .customerEmail(payment.getCustomerEmail())
                .failureReason(payment.getFailureReason())
                .createdAt(payment.getCreatedAt())
                .completedAt(payment.getCompletedAt())
                .build();
    }
}