package com.intellisupport.ai.orchestrator.Client;


import com.intellisupport.ai.orchestrator.DTO.PaymentLookupResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(
        name = "payment-service",
        url = "${services.payment.url}"
)
public interface PaymentServiceClient {

    @GetMapping("/api/payments/order/{orderNumber}")
    List<PaymentLookupResponse> getPaymentsByOrderNumber(
            @PathVariable("orderNumber") String orderNumber
    );

    @GetMapping("/api/payments/customer/{customerId}")
    List<PaymentLookupResponse> getPaymentsByCustomerId(
            @PathVariable("customerId") Long customerId
    );
}