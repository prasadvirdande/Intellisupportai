package com.intellisupport.ai.orchestrator.Tools;
import com.intellisupport.ai.orchestrator.Client.PaymentServiceClient;
import com.intellisupport.ai.orchestrator.DTO.PaymentLookupResponse;
import lombok.RequiredArgsConstructor;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PaymentTools {

    private final PaymentServiceClient paymentServiceClient;

    @Tool(description = """
            Retrieve all payment attempts associated with an order.
            Use this tool when a customer asks about payment status,
            payment success, payment failure or payment attempts.
            Requires the order number.
            """)
    public List<PaymentLookupResponse> getPaymentStatus(
            String orderNumber) {

        return paymentServiceClient
                .getPaymentsByOrderNumber(orderNumber);
    }


    @Tool(description = """
            Retrieve the payment transaction history of a customer.
            Use this tool when a customer asks about previous payments.
            Requires the customer ID from authenticated customer context.
            """)
    public List<PaymentLookupResponse> getPaymentHistory(
            Long customerId) {

        return paymentServiceClient
                .getPaymentsByCustomerId(customerId);
    }
}