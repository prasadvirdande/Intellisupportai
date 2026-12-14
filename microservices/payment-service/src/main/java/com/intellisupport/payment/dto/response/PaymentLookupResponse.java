package com.intellisupport.payment.dto.response;

import com.intellisupport.payment.entity.enums.PaymentStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class PaymentLookupResponse {

    private String paymentReference;

    private String orderNumber;

    private Long customerId;

    private BigDecimal amount;

    private String currency;

    private PaymentStatus status;

    private String stripePaymentIntentId;

    private LocalDateTime createdAt;
}