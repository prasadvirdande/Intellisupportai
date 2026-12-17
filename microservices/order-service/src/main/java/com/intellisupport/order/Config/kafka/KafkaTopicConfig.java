package com.intellisupport.order.Config.kafka;

import com.intellisupport.order.DTO.event.ProductEvent;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic productEventsTopic() {
        return TopicBuilder.name("product-events")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public KafkaTemplate<String, ProductEvent> kafkaTemplate(
            ProducerFactory<String, ProductEvent> producerFactory) {

        return new KafkaTemplate<>(producerFactory);
    }
}