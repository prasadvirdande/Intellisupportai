package com.intellisupport.order.DTO.event;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductEvent {

    private UUID eventId;

    private String eventType;

    private Long productId;

    private String productCode;

    private String name;

    private String description;

    private BigDecimal price;

    private String status;

    private LocalDateTime occurredAt;

    private LocalDateTime createdAt;
}
