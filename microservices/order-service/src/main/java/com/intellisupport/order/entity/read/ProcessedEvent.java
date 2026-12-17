package com.intellisupport.order.entity.read;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;
import java.time.LocalDateTime;

@Entity
@Table(name = "processed_events")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProcessedEvent {

    @Id
    private UUID eventId;

    private LocalDateTime processedAt;

    @PrePersist
    public void onCreate() {
        processedAt = LocalDateTime.now();
    }
}