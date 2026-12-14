package com.intellisupport.payment.service;

import com.intellisupport.payment.Repository.PaymentRepository;
import com.intellisupport.payment.Repository.ProcessedWebhookEventRepository;
import com.intellisupport.payment.client.OrderServiceClient;

import com.intellisupport.payment.entity.Payment;
import com.intellisupport.payment.entity.ProcessedWebhookEvent;
import com.intellisupport.payment.entity.enums.PaymentStatus;

import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.StripeObject;
import com.stripe.model.PaymentIntent;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentWebhookService {

    private final PaymentRepository paymentRepository;
    private final OrderServiceClient orderServiceClient;
    private final ProcessedWebhookEventRepository processedWebhookEventRepository;

    @Value("${stripe.webhook-secret}")
    private String webhookSecret;

    @Transactional
    public void processWebhook(String payload, String signature)
            throws SignatureVerificationException {

        // 1. Verify Stripe webhook signature
        Event event = Webhook.constructEvent(
                payload,
                signature,
                webhookSecret
        );

        // 2. Extract event ID and type
        String eventId = event.getId();
        String eventType = event.getType();

        System.out.println("Stripe Webhook Event: " + eventType);

        // 3. Check duplicate event
        if (processedWebhookEventRepository.existsByStripeEventId(eventId)) {

            System.out.println("Duplicate event ignored: " + eventId);
            return;
        }

        // 4. Process Stripe events
        switch (eventType) {

            case "checkout.session.completed" -> {

                Session session = extractSession(event);

                if ("paid".equals(session.getPaymentStatus())) {

                    updatePaymentStatus(
                            session.getId(),
                            PaymentStatus.SUCCESS
                    );

                    // Confirm corresponding order
                    confirmOrder(session);

                } else {

                    updatePaymentStatus(
                            session.getId(),
                            PaymentStatus.PROCESSING
                    );
                }
            }

            case "checkout.session.async_payment_succeeded" -> {

                Session session = extractSession(event);

                updatePaymentStatus(
                        session.getId(),
                        PaymentStatus.SUCCESS
                );

                // Confirm corresponding order
                confirmOrder(session);
            }

            case "checkout.session.async_payment_failed" -> {

                Session session = extractSession(event);

                updatePaymentStatus(
                        session.getId(),
                        PaymentStatus.FAILED
                );
            }

            // New handler: Individual card/payment attempt failure
            case "payment_intent.payment_failed" -> {

                PaymentIntent paymentIntent = extractPaymentIntent(event);

                String paymentReference = paymentIntent.getMetadata() != null
                        ? paymentIntent.getMetadata().get("paymentReference")
                        : null;

                if (paymentReference == null || paymentReference.isBlank()) {

                    throw new IllegalStateException(
                            "Payment reference missing from PaymentIntent metadata"
                    );
                }

                Payment payment = paymentRepository
                        .findByPaymentReference(paymentReference)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Payment not found: " + paymentReference
                                )
                        );

                // Never overwrite a successful payment
                if (payment.getStatus() != PaymentStatus.SUCCESS) {

                    payment.setStripePaymentIntentId(paymentIntent.getId());

                    payment.setStatus(PaymentStatus.FAILED);

                    paymentRepository.save(payment);
                }

                System.out.println(
                        "Payment attempt failed: " + paymentReference
                );
            }

            default -> System.out.println(
                    "Ignoring unsupported Stripe event: " + eventType
            );
        }

        // 5. Store processed event ID
        ProcessedWebhookEvent processedEvent =
                ProcessedWebhookEvent.builder()
                        .stripeEventId(eventId)
                        .eventType(eventType)
                        .build();

        processedWebhookEventRepository.save(processedEvent);
    }


    // Extract Checkout Session from Stripe event
    private Session extractSession(Event event) {

        var deserializer = event.getDataObjectDeserializer();

        StripeObject stripeObject;

        var optionalObject = deserializer.getObject();

        if (optionalObject.isPresent()) {

            stripeObject = optionalObject.get();

        } else {

            try {

                stripeObject = deserializer.deserializeUnsafe();

            } catch (Exception exception) {

                throw new IllegalStateException(
                        "Unable to deserialize Stripe Checkout Session. "
                                + "Event API version: " + event.getApiVersion(),
                        exception
                );
            }
        }

        if (!(stripeObject instanceof Session session)) {

            throw new IllegalStateException(
                    "Unexpected Stripe event object type"
            );
        }

        return session;
    }


    // Extract PaymentIntent from Stripe event
    private PaymentIntent extractPaymentIntent(Event event) {

        var deserializer = event.getDataObjectDeserializer();

        StripeObject stripeObject;

        var optionalObject = deserializer.getObject();

        if (optionalObject.isPresent()) {

            stripeObject = optionalObject.get();

        } else {

            try {

                stripeObject = deserializer.deserializeUnsafe();

            } catch (Exception exception) {

                throw new IllegalStateException(
                        "Unable to deserialize Stripe PaymentIntent. "
                                + "Event API version: " + event.getApiVersion(),
                        exception
                );
            }
        }

        if (!(stripeObject instanceof PaymentIntent paymentIntent)) {

            throw new IllegalStateException(
                    "Unexpected Stripe event object type"
            );
        }

        return paymentIntent;
    }


    // Update payment status in PostgreSQL
    private void updatePaymentStatus(
            String stripeSessionId,
            PaymentStatus status) {

        Payment payment = paymentRepository
                .findByStripeSessionId(stripeSessionId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Payment not found for Stripe Session: "
                                        + stripeSessionId
                        )
                );

        // Never overwrite successful payment
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return;
        }

        payment.setStatus(status);

        paymentRepository.save(payment);

        System.out.println(
                "Payment " + payment.getPaymentReference()
                        + " updated to " + status
        );
    }


    // Notify Order Service after successful payment
    private void confirmOrder(Session session) {

        String orderNumber = session.getClientReferenceId();

        if (orderNumber == null || orderNumber.isBlank()) {

            throw new IllegalStateException(
                    "Order number missing from Stripe Checkout Session"
            );
        }

        orderServiceClient.confirmOrder(orderNumber);

        System.out.println(
                "Order " + orderNumber + " confirmed successfully"
        );
    }

}