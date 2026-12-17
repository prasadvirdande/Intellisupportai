package com.intellisupport.order.kafka;

import com.intellisupport.order.DTO.event.ProductEvent;
import com.intellisupport.order.Service.ProductReadService;

import lombok.RequiredArgsConstructor;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProductEventConsumer {

    private final ProductReadService productReadService;

    @KafkaListener(
            topics = "product-events",
            groupId = "product-read-group"
    )
    public void consume(
            ProductEvent event,
            Acknowledgment acknowledgment
    ) {

        productReadService.processEvent(event);

        acknowledgment.acknowledge();
    }
}