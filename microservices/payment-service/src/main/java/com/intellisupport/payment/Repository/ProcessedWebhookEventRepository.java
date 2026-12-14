package com.intellisupport.payment.Repository;

import com.intellisupport.payment.entity.ProcessedWebhookEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedWebhookEventRepository
        extends JpaRepository<ProcessedWebhookEvent, Long> {

    boolean existsByStripeEventId(String stripeEventId);

}