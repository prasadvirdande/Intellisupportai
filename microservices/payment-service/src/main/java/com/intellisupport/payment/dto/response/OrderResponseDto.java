package com.intellisupport.payment.dto.response;
import com.intellisupport.payment.entity.enums.OrderStatus;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderResponseDto {

    private Long id;

    private String orderNumber;

    private Long customerId;

    private BigDecimal totalAmount;

    private OrderStatus status;
}