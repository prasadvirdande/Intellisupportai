package com.intellisupport.ai.orchestrator.DTO;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderItemLookupResponse {

    private Long productId;

    private String productCode;

    private String productName;

    private Integer quantity;

    private BigDecimal unitPrice;

    private BigDecimal subtotal;
}