package com.intellisupport.order.Controller;

import com.intellisupport.order.DTO.request.CreateOrderRequest;
import com.intellisupport.order.DTO.response.OrderResponse;
import com.intellisupport.order.Service.OrderService;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;


    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(
            @Valid @RequestBody CreateOrderRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(orderService.createOrder(request));
    }


    @GetMapping("/{orderNumber}")
    public ResponseEntity<OrderResponse> getOrder(
            @PathVariable String orderNumber) {

        return ResponseEntity.ok(
                orderService.getOrderByOrderNumber(orderNumber)
        );
    }


    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<OrderResponse>> getCustomerOrders(
            @PathVariable Long customerId) {

        return ResponseEntity.ok(
                orderService.getCustomerOrders(customerId)
        );
    }
    @PutMapping("/{orderNumber}/confirm")
    public ResponseEntity<Void> confirmOrder(
            @PathVariable String orderNumber) {

        orderService.confirmOrder(orderNumber);

        return ResponseEntity.ok().build();
    }
    @PutMapping("/{orderNumber}/payment-pending")
    public ResponseEntity<Void> markPaymentPending(
            @PathVariable String orderNumber) {

        orderService.markPaymentPending(orderNumber);

        return ResponseEntity.ok().build();
    }

    @PutMapping("/{orderNumber}/payment-failed")
    public ResponseEntity<Void> markPaymentFailed(
            @PathVariable String orderNumber) {

        orderService.markPaymentFailed(orderNumber);

        return ResponseEntity.ok().build();
    }
}