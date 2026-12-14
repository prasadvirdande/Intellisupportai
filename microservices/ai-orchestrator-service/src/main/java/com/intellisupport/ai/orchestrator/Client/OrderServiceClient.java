package com.intellisupport.ai.orchestrator.Client;



import com.intellisupport.ai.orchestrator.DTO.OrderLookupResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(
        name = "order-service",
        url = "${services.order.url}"
)
public interface OrderServiceClient {

    @GetMapping("/api/orders/{orderNumber}")
    OrderLookupResponse getOrderByOrderNumber(
            @PathVariable("orderNumber") String orderNumber
    );

    @GetMapping("/api/orders/customer/{customerId}")
    List<OrderLookupResponse> getCustomerOrderHistory(
            @PathVariable("customerId") Long customerId
    );
}
