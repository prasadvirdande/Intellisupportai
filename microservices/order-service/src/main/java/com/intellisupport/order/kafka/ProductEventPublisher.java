package com.intellisupport.order.kafka;


import com.intellisupport.order.DTO.event.ProductEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@RequiredArgsConstructor
@Component
public class ProductEventPublisher {
    private final String TOPIC="product-events";
    private final KafkaTemplate<String , ProductEvent> kafkaTemplate;

    public CompletableFuture<SendResult<String, ProductEvent>> sendProductEvent(
            ProductEvent productEvent) {

        return kafkaTemplate.send(
                TOPIC,
                productEvent.getProductCode(),
                productEvent
        );
    }
}
