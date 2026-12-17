package com.intellisupport.order.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.intellisupport.order.DTO.event.ProductEvent;
import com.intellisupport.order.kafka.ProductEventPublisher;
import com.intellisupport.order.outbox.entity.OutboxEvent;
import com.intellisupport.order.outbox.repository.OutboxEventRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxPublisherService {

    private final OutboxEventRepository outboxEventRepository;
    private final ProductEventPublisher productEventPublisher;
    private final ObjectMapper objectMapper;

    @Scheduled(fixedDelay = 2000)
    public void publishOutboxEvents() {

        List<OutboxEvent> events =
                outboxEventRepository
                        .findByPublishedFalseOrderByCreatedAtAsc();

        if (events.isEmpty()) {
            return;
        }

        log.info("Found {} unpublished outbox events", events.size());

        for (OutboxEvent outboxEvent : events) {

            try {
                ProductEvent event = objectMapper.readValue(
                        outboxEvent.getPayload(),
                        ProductEvent.class
                );


                productEventPublisher
                        .sendProductEvent(event)
                        .get(10, TimeUnit.SECONDS);

                outboxEvent.setPublished(true);
                outboxEvent.setPublishedAt(LocalDateTime.now());

                outboxEventRepository.save(outboxEvent);

                log.info(
                        "Successfully published event: {}",
                        outboxEvent.getEventId()
                );

            } catch (Exception exception) {

                log.error(
                        "Failed to publish event: {}",
                        outboxEvent.getEventId(),
                        exception
                );
            }
        }
    }
}
