package com.intellisupport.payment.entity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "processed_webhook_events",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_stripe_event_id",
                        columnNames = "stripe_event_id"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProcessedWebhookEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "stripe_event_id", nullable = false, unique = true)
    private String stripeEventId;

    @Column(nullable = false)
    private String eventType;

    private LocalDateTime processedAt;

    @PrePersist
    public void onCreate() {
        processedAt = LocalDateTime.now();
    }
}