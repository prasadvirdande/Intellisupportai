package com.intellisupport.order.DTO.response;
import com.intellisupport.order.entity.ProductStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class ProductResponse {

    private Long id;

    private String productCode;

    private String name;

    private String description;

    private BigDecimal price;

    private ProductStatus status;
}