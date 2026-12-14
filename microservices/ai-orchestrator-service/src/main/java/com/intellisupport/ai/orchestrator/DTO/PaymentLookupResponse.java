package com.intellisupport.ai.orchestrator.DTO;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PaymentLookupResponse {

    private String paymentReference;

    private String orderNumber;

    private Long customerId;

    private BigDecimal amount;

    private String currency;

    private String status;

    private String stripePaymentIntentId;

    private LocalDateTime createdAt;
}