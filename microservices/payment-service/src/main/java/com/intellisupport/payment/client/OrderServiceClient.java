package com.intellisupport.payment.client;

import com.intellisupport.payment.dto.response.OrderResponseDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(
        name = "order-service",
        url = "${services.order.url}"
)
public interface OrderServiceClient {

    @GetMapping("/api/orders/{orderNumber}")
    OrderResponseDto getOrderByOrderNumber(
            @PathVariable("orderNumber") String orderNumber
    );

    @PutMapping("/api/orders/{orderNumber}/payment-pending")
    void markPaymentPending(
            @PathVariable("orderNumber") String orderNumber
    );

    @PutMapping("/api/orders/{orderNumber}/confirm")
    void confirmOrder(
            @PathVariable("orderNumber") String orderNumber
    );
    @PutMapping("/api/orders/{orderNumber}/payment-failed")
    void markPaymentFailed(
            @PathVariable("orderNumber") String orderNumber
    );
}