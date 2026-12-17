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

        Event event = Webhook.constructEvent(
                payload,
                signature,
                webhookSecret
        );

        String eventId = event.getId();
        String eventType = event.getType();

        System.out.println("Stripe Webhook Event: " + eventType);

        if (processedWebhookEventRepository.existsByStripeEventId(eventId)) {
            System.out.println("Duplicate event ignored: " + eventId);
            return;
        }

        switch (eventType) {

            case "checkout.session.completed" -> {

                Session session = extractSession(event);

                String paymentIntentId = session.getPaymentIntent();

                if ("paid".equals(session.getPaymentStatus())) {

                    updatePaymentStatus(
                            session.getId(),
                            PaymentStatus.SUCCESS,
                            paymentIntentId
                    );

                    confirmOrder(session);

                } else {

                    updatePaymentStatus(
                            session.getId(),
                            PaymentStatus.PROCESSING,
                            paymentIntentId
                    );
                }
            }

            case "checkout.session.async_payment_succeeded" -> {

                Session session = extractSession(event);

                updatePaymentStatus(
                        session.getId(),
                        PaymentStatus.SUCCESS,
                        session.getPaymentIntent()
                );

                confirmOrder(session);
            }

            case "checkout.session.async_payment_failed" -> {

                Session session = extractSession(event);

                updatePaymentStatus(
                        session.getId(),
                        PaymentStatus.FAILED,
                        session.getPaymentIntent()
                );
            }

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

        ProcessedWebhookEvent processedEvent =
                ProcessedWebhookEvent.builder()
                        .stripeEventId(eventId)
                        .eventType(eventType)
                        .build();

        processedWebhookEventRepository.save(processedEvent);
    }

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

    private void updatePaymentStatus(
            String stripeSessionId,
            PaymentStatus status,
            String paymentIntentId) {

        Payment payment = paymentRepository
                .findByStripeSessionId(stripeSessionId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Payment not found for Stripe Session: "
                                        + stripeSessionId
                        )
                );


        if (paymentIntentId != null && !paymentIntentId.isBlank()) {
            payment.setStripePaymentIntentId(paymentIntentId);
        }

        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            payment.setStatus(status);
        }

        paymentRepository.save(payment);

        System.out.println(
                "Payment " + payment.getPaymentReference()
                        + " updated. Status: " + payment.getStatus()
                        + ", PaymentIntent: " + payment.getStripePaymentIntentId()
        );
    }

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