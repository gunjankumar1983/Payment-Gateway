package com.Payment.Payment.Gateway.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefundResponse {

    private String transactionId;
    private String refundId;
    private BigDecimal refundAmount;
    private String status;
    private String message;
}