package com.intellisupport.payment.controller;

import com.intellisupport.payment.dto.request.CreatePaymentRequest;
import com.intellisupport.payment.dto.response.PaymentLookupResponse;
import com.intellisupport.payment.dto.response.PaymentResponse;
import com.intellisupport.payment.service.PaymentService;

import com.intellisupport.payment.service.PaymentWebhookService;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final PaymentWebhookService paymentWebhookService;

    @PostMapping("/create")
    public ResponseEntity<PaymentResponse> createPayment(
            @Valid @RequestBody CreatePaymentRequest request)
            throws StripeException {

        PaymentResponse response = paymentService.createPayment(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping(
            value = "/webhook",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<String> handleStripeWebhook(
            @RequestBody String payload,
            @RequestHeader("Stripe-Signature") String signature) {

        try {

            paymentWebhookService.processWebhook(payload, signature);

            return ResponseEntity.ok("Webhook processed successfully");

        } catch (SignatureVerificationException exception) {

            return ResponseEntity
                    .badRequest()
                    .body("Invalid Stripe webhook signature");
        }
    }
    @GetMapping("/order/{orderNumber}")
    public ResponseEntity<List<PaymentLookupResponse>> getPaymentsByOrderNumber(
            @PathVariable String orderNumber) {

        return ResponseEntity.ok(
                paymentService.getPaymentsByOrderNumber(orderNumber)
        );
    }


    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<PaymentLookupResponse>> getPaymentsByCustomerId(
            @PathVariable Long customerId) {

        return ResponseEntity.ok(
                paymentService.getPaymentsByCustomerId(customerId)
        );
    }
}
