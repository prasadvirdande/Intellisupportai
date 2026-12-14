package com.intellisupport.ai.orchestrator.Tools;


import com.intellisupport.ai.orchestrator.DTO.OrderLookupResponse;
import com.intellisupport.ai.orchestrator.Client.OrderServiceClient;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class OrderTools {

    private final OrderServiceClient orderServiceClient;

    @Tool(description = """
            Retrieve complete order details using an order number.
            Use this tool when a customer asks about a specific order,
            including its status, total amount, ordered products,
            quantities, prices, and creation date.
            Requires the order number.
            """)
    public OrderLookupResponse getOrderDetails(String orderNumber) {

        return orderServiceClient.getOrderByOrderNumber(orderNumber);
    }

    @Tool(description = """
            Retrieve the complete order history of a customer.
            Use this tool when a customer asks about their previous orders,
            order history, or all orders they have placed.
            Requires the customer ID.
            """)
    public List<OrderLookupResponse> getCustomerOrderHistory(Long customerId) {

        return orderServiceClient.getCustomerOrderHistory(customerId);
    }
}