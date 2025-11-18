package com.Payment.Payment.Gateway.PaymentController;

import com.Payment.Payment.Gateway.dto.PaymentRequest;
import com.Payment.Payment.Gateway.dto.PaymentResponse;
import com.Payment.Payment.Gateway.dto.RefundRequest;
import com.Payment.Payment.Gateway.dto.RefundResponse;
import com.Payment.Payment.Gateway.enums.PaymentStatus;
import com.Payment.Payment.Gateway.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/initiate")
    public ResponseEntity<PaymentResponse> initiatePayment(
            @Valid @RequestBody PaymentRequest request) {
        log.info("Received payment initiation request for order: {}", request.getOrderId());
        PaymentResponse response = paymentService.initiatePayment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/verify/{transactionId}")
    public ResponseEntity<PaymentResponse> verifyPayment(@PathVariable String transactionId) {
        log.info("Received payment verification request: {}", transactionId);
        PaymentResponse response = paymentService.verifyPayment(transactionId);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refund")
    public ResponseEntity<RefundResponse> refundPayment(
            @Valid @RequestBody RefundRequest request) {
        log.info("Received refund request for transaction: {}", request.getTransactionId());
        RefundResponse response = paymentService.refundPayment(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/transaction/{transactionId}")
    public ResponseEntity<PaymentResponse> getPaymentByTransactionId(
            @PathVariable String transactionId) {
        log.info("Fetching payment by transaction ID: {}", transactionId);
        PaymentResponse response = paymentService.getPaymentByTransactionId(transactionId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/order/{orderId}")
    public ResponseEntity<PaymentResponse> getPaymentByOrderId(
            @PathVariable String orderId) {
        log.info("Fetching payment by order ID: {}", orderId);
        PaymentResponse response = paymentService.getPaymentByOrderId(orderId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<PaymentResponse>> getPaymentsByUserId(
            @PathVariable String userId) {
        log.info("Fetching payments for user: {}", userId);
        List<PaymentResponse> responses = paymentService.getPaymentsByUserId(userId);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<PaymentResponse>> getPaymentsByStatus(
            @PathVariable PaymentStatus status) {
        log.info("Fetching payments with status: {}", status);
        List<PaymentResponse> responses = paymentService.getPaymentsByStatus(status);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("Payment Service is running");
    }
}
