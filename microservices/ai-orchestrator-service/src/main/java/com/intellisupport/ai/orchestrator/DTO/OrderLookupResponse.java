package com.intellisupport.ai.orchestrator.DTO;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderLookupResponse {

    private Long id;

    private String orderNumber;

    private Long customerId;

    private BigDecimal totalAmount;

    private String status;

    private List<OrderItemLookupResponse> items;

    private LocalDateTime createdAt;
}