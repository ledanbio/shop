package org.ledanbio.shop.order.kafka.idempotency;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Idempotency marker for consumed Kafka events (plan step 7). Consumers must
 * process each {@code eventId} exactly once; this table is the dedup store.
 * Because a business transaction and its marker are committed together, a
 * duplicate redelivery (at-least-once from Kafka) is skipped.
 */
@Entity
@Table(name = "consumed_events", schema = "shop_orders",
        uniqueConstraints = @UniqueConstraint(name = "uk_consumed_event_id", columnNames = "event_id"))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConsumedEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, length = 64)
    private String eventId;

    @Column(name = "consumer", nullable = false, length = 64)
    private String consumer;

    @Column(name = "received_at", nullable = false, updatable = false)
    private Instant receivedAt;

    @PrePersist
    protected void onCreate() {
        if (receivedAt == null) {
            receivedAt = Instant.now();
        }
    }
}