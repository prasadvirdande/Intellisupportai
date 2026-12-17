package com.intellisupport.order.Service;

import com.intellisupport.order.DTO.request.CreateOrderRequest;
import com.intellisupport.order.DTO.request.OrderItemRequest;

import com.intellisupport.order.DTO.response.OrderItemResponse;
import com.intellisupport.order.DTO.response.OrderResponse;
import com.intellisupport.order.client.UserClient;
import com.intellisupport.order.entity.*;


import com.intellisupport.order.repository.OrderRepository;
import com.intellisupport.order.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserClient userClient;

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {

        CustomerOrder order = CustomerOrder.builder()
                .customerId((long) userClient.getUserById(Math.toIntExact(request.getCustomerId())).id())
                .orderNumber(generateOrderNumber())
                .totalAmount(BigDecimal.ZERO)
                .status(OrderStatus.CREATED)
                .items(new ArrayList<>())
                .build();

        BigDecimal totalAmount = BigDecimal.ZERO;

        Set<String> processedProducts = new HashSet<>();

        for (OrderItemRequest itemRequest : request.getItems()) {

            if (!processedProducts.add(itemRequest.getProductCode())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Duplicate product: " + itemRequest.getProductCode()
                );
            }

            Product product = productRepository
                    .findByProductCode(itemRequest.getProductCode())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Product not found: " + itemRequest.getProductCode()
                    ));

            if (product.getStatus() != ProductStatus.AVAILABLE) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Product is not available: " + product.getName()
                );
            }

            BigDecimal unitPrice = product.getPrice();

            BigDecimal subtotal = unitPrice.multiply(
                    BigDecimal.valueOf(itemRequest.getQuantity())
            );

            OrderItem orderItem = OrderItem.builder()
                    .customerOrder(order)
                    .productId(product.getId())
                    .productCode(product.getProductCode())
                    .productName(product.getName())
                    .quantity(itemRequest.getQuantity())
                    .unitPrice(unitPrice)
                    .subtotal(subtotal)
                    .build();

            order.getItems().add(orderItem);

            totalAmount = totalAmount.add(subtotal);
        }

        order.setTotalAmount(totalAmount);

        CustomerOrder savedOrder = orderRepository.save(order);

        return mapToResponse(savedOrder);
    }


    @Transactional(readOnly = true)
    public OrderResponse getOrderByOrderNumber(String orderNumber) {

        CustomerOrder order = orderRepository
                .findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found"
                ));

        return mapToResponse(order);
    }


    @Transactional(readOnly = true)
    public List<OrderResponse> getCustomerOrders(Long customerId) {

        return orderRepository
                .findByCustomerIdOrderByCreatedAtDesc(customerId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private String generateOrderNumber() {

        return "ORD-" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase();
    }

    // Entity To DTO
    private OrderResponse mapToResponse(CustomerOrder order) {

        List<OrderItemResponse> items = order.getItems()
                .stream()
                .map(item -> OrderItemResponse.builder()
                        .productId(item.getProductId())
                        .productCode(item.getProductCode())
                        .productName(item.getProductName())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getUnitPrice())
                        .subtotal(item.getSubtotal())
                        .build())
                .toList();

        return OrderResponse.builder()
                .id(order.getId())
                .orderNumber(order.getOrderNumber())
                .customerId(order.getCustomerId())
                .totalAmount(order.getTotalAmount())
                .status(order.getStatus())
                .items(items)
                .createdAt(order.getCreatedAt())
                .build();
    }

    @Transactional
    public void confirmOrder(String orderNumber) {

        CustomerOrder order = orderRepository
                .findByOrderNumber(orderNumber)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Order not found"
                        )
                );

        // Idempotency: already confirmed
        if (order.getStatus() == OrderStatus.CONFIRMED) {
            return;
        }

        if (order.getStatus() != OrderStatus.PAYMENT_PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Order is not awaiting payment"
            );
        }

        order.setStatus(OrderStatus.CONFIRMED);

        orderRepository.save(order);
    }
    @Transactional
    public void markPaymentPending(String orderNumber) {

        CustomerOrder order = orderRepository
                .findByOrderNumber(orderNumber)
                .orElseThrow(() ->
                        new RuntimeException("Order not found")
                );

        // Idempotency: already pending
        if (order.getStatus() == OrderStatus.PAYMENT_PENDING) {
            return;
        }

        // Only these statuses can initiate payment
        if (order.getStatus() != OrderStatus.CREATED
                && order.getStatus() != OrderStatus.PAYMENT_FAILED) {

            throw new IllegalStateException(
                    "Order is not eligible for payment"
            );
        }

        order.setStatus(OrderStatus.PAYMENT_PENDING);

        orderRepository.save(order);
    }
    @Transactional
    public void markPaymentFailed(String orderNumber) {

        CustomerOrder order = orderRepository
                .findByOrderNumber(orderNumber)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Order not found"
                        )
                );

        // Already failed: idempotent operation
        if (order.getStatus() == OrderStatus.PAYMENT_FAILED) {
            return;
        }

        // Only pending payments can transition to failed
        if (order.getStatus() != OrderStatus.PAYMENT_PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Order is not awaiting payment"
            );
        }

        order.setStatus(OrderStatus.PAYMENT_FAILED);

        orderRepository.save(order);
    }
}
