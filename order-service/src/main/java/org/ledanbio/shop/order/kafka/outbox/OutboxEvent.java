package org.ledanbio.shop.order.kafka.outbox;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Transactional outbox row (plan step 7). The business change and the event
 * are committed in one DB transaction; the {@link OutboxRelay} polls
 * unpublished rows and forwards them to Kafka, then marks them published.
 * This gives at-least-once delivery and a durable log for the saga.
 */
@Entity
@Table(name = "outbox_events", schema = "shop_orders",
        uniqueConstraints = @UniqueConstraint(name = "uk_outbox_event_id", columnNames = "event_id"))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, length = 64)
    private String eventId;

    @Column(name = "event_type", nullable = false, length = 64)
    private String eventType;

    @Column(name = "aggregate_id", nullable = false, length = 64)
    private String aggregateId;

    /** Raw JSON of the business payload. */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;
}