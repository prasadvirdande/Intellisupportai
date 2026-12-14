package com.intellisupport.payment.service;

import com.intellisupport.payment.Repository.PaymentRepository;
import com.intellisupport.payment.client.OrderServiceClient;

import com.intellisupport.payment.dto.request.CreatePaymentRequest;
import com.intellisupport.payment.dto.response.OrderResponseDto;
import com.intellisupport.payment.dto.response.PaymentLookupResponse;
import com.intellisupport.payment.dto.response.PaymentResponse;

import com.intellisupport.payment.entity.Payment;
import com.intellisupport.payment.entity.enums.OrderStatus;
import com.intellisupport.payment.entity.enums.PaymentStatus;

import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderServiceClient orderServiceClient;
    private final StripeClient stripeClient;

    @Value("${stripe.success-url}")
    private String successUrl;

    @Value("${stripe.cancel-url}")
    private String cancelUrl;


    public PaymentResponse createPayment(CreatePaymentRequest request)
            throws StripeException {

        // 1. Fetch order details from Order Service
        OrderResponseDto order =
                orderServiceClient.getOrderByOrderNumber(
                        request.getOrderNumber()
                );

        // 2. Validate order status
        if (order.getStatus() != OrderStatus.CREATED
                && order.getStatus() != OrderStatus.PAYMENT_FAILED) {

            throw new IllegalStateException(
                    "Order is not eligible for payment"
            );
        }

        // 3. Validate order amount
        BigDecimal amount = order.getTotalAmount();

        if (amount == null
                || amount.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Invalid order amount"
            );
        }

        // 4. Generate unique payment reference
        String paymentReference = "PAY-" + UUID.randomUUID();

        // 5. Convert INR to paise
        long amountInPaise = amount
                .movePointRight(2)
                .longValueExact();

        // 6. Mark order as PAYMENT_PENDING
        orderServiceClient.markPaymentPending(
                order.getOrderNumber()
        );

        // 7. Create Stripe Checkout Session
        SessionCreateParams params =
                SessionCreateParams.builder()

                        .setMode(SessionCreateParams.Mode.PAYMENT)

                        .setSuccessUrl(successUrl)

                        .setCancelUrl(cancelUrl)

                        .setClientReferenceId(
                                order.getOrderNumber()
                        )

                        // Checkout Session metadata
                        .putMetadata(
                                "orderNumber",
                                order.getOrderNumber()
                        )

                        .putMetadata(
                                "customerId",
                                order.getCustomerId().toString()
                        )

                        // PaymentIntent metadata
                        .setPaymentIntentData(
                                SessionCreateParams.PaymentIntentData.builder()
                                        .putMetadata(
                                                "paymentReference",
                                                paymentReference
                                        )
                                        .putMetadata(
                                                "orderNumber",
                                                order.getOrderNumber()
                                        )
                                        .putMetadata(
                                                "customerId",
                                                order.getCustomerId().toString()
                                        )
                                        .build()
                        )

                        .addLineItem(
                                SessionCreateParams.LineItem.builder()

                                        .setQuantity(1L)

                                        .setPriceData(
                                                SessionCreateParams.LineItem.PriceData.builder()
                                                        .setCurrency("inr")
                                                        .setUnitAmount(amountInPaise)
                                                        .setProductData(
                                                                SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                                                        .setName("Order " + order.getOrderNumber())
                                                                        .build()).build()).build()).build();
        Session session;

        try {

            session = stripeClient.v1()
                    .checkout()
                    .sessions()
                    .create(params);

        } catch (StripeException exception) {

            try {

                orderServiceClient.markPaymentFailed(
                        order.getOrderNumber()
                );

            } catch (Exception compensationException) {

                exception.addSuppressed(compensationException);
            }

            throw exception;
        }

        Payment payment = Payment.builder()

                .paymentReference(paymentReference)

                .orderNumber(order.getOrderNumber())

                .customerId(order.getCustomerId())

                .amount(amount)

                .currency("INR")

                .status(PaymentStatus.PENDING)

                .stripeSessionId(session.getId())

                .stripePaymentIntentId(session.getPaymentIntent())

                .build();

        Payment savedPayment = paymentRepository.save(payment);

        return PaymentResponse.builder()

                .id(savedPayment.getId())

                .paymentReference(savedPayment.getPaymentReference())

                .orderNumber(savedPayment.getOrderNumber())

                .customerId(savedPayment.getCustomerId())

                .amount(savedPayment.getAmount())

                .currency(savedPayment.getCurrency())

                .status(savedPayment.getStatus())

                .stripeSessionId(session.getId())

                .checkoutUrl(session.getUrl())

                .createdAt(savedPayment.getCreatedAt())

                .build();
    }

    public List<PaymentLookupResponse> getPaymentsByOrderNumber(
            String orderNumber) {

        return paymentRepository.findByOrderNumber(orderNumber)
                .stream()
                .map(this::mapToPaymentLookupResponse)
                .toList();
    }


    // Get payment history associated with a customer
    public List<PaymentLookupResponse> getPaymentsByCustomerId(
            Long customerId) {

        return paymentRepository
                .findByCustomerIdOrderByCreatedAtDesc(customerId)
                .stream()
                .map(this::mapToPaymentLookupResponse)
                .toList();
    }


    // Convert Payment entity into response DTO
    private PaymentLookupResponse mapToPaymentLookupResponse(
            Payment payment) {

        return PaymentLookupResponse.builder()

                .paymentReference(payment.getPaymentReference())

                .orderNumber(payment.getOrderNumber())

                .customerId(payment.getCustomerId())

                .amount(payment.getAmount())

                .currency(payment.getCurrency())

                .status(payment.getStatus())

                .stripePaymentIntentId(
                        payment.getStripePaymentIntentId()
                )

                .createdAt(payment.getCreatedAt())

                .build();
    }
}