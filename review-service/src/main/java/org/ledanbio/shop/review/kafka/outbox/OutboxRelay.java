package org.ledanbio.shop.review.kafka.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.review.kafka.domain.IntegrationEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Polling outbox relay for review-service (plan step 8). Polls unpublished
 * {@code shop_reviews.outbox_events} rows and publishes them to
 * {@code review.events}. At-least-once delivery; consumers (catalog-service)
 * are idempotent.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxRelay {

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${app.outbox.relay-enabled:true}")
    private boolean relayEnabled;

    @Value("${app.outbox.poll-ms:2000}")
    private long pollMs;

    @Value("${app.outbox.batch-size:100}")
    private int batchSize;

    @Value("${app.kafka.topic.review-events:review.events}")
    private String reviewEventsTopic;

    @Scheduled(fixedDelayString = "${app.outbox.poll-ms:2000}")
    @Transactional
    public void relay() {
        if (!relayEnabled) {
            return;
        }
        List<OutboxEvent> pending = outboxEventRepository.findPending(PageRequest.of(0, batchSize));
        for (OutboxEvent event : pending) {
            try {
                IntegrationEvent integrationEvent = new IntegrationEvent(
                        event.getEventId(),
                        event.getEventType(),
                        event.getAggregateId(),
                        event.getPayload(),
                        event.getCreatedAt());
                kafkaTemplate.send(reviewEventsTopic, event.getAggregateId(), integrationEvent.toEnvelopeJson())
                        .get(5, java.util.concurrent.TimeUnit.SECONDS);
                outboxEventRepository.markPublished(event.getId(), Instant.now());
                log.info("Review outbox relay published {} for {}", event.getEventType(), event.getAggregateId());
            } catch (Exception e) {
                log.warn("Review outbox relay failed for event {} ({}): {}", event.getEventId(),
                        event.getEventType(), e.getMessage());
                return;
            }
        }
    }
}