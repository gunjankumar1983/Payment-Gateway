package com.Payment.Payment.Gateway.dto;


import com.Payment.Payment.Gateway.enums.Currency;
import com.Payment.Payment.Gateway.enums.PaymentMethod;
import com.Payment.Payment.Gateway.enums.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {

    private Long id;
    private String transactionId;
    private String orderId;
    private String userId;
    private BigDecimal amount;
    private Currency currency;
    private PaymentMethod paymentMethod;
    private PaymentStatus status;
    private String paymentGatewayTransactionId;
    private String description;
    private String customerEmail;
    private String failureReason;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
    private String paymentUrl;
}
