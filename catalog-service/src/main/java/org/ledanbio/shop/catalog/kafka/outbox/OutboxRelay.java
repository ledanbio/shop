package org.ledanbio.shop.catalog.kafka.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.catalog.kafka.domain.IntegrationEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Polling outbox relay for catalog-service (plan step 7). Polls unpublished
 * {@code shop_catalog.outbox_events} rows and publishes them to
 * {@code catalog.stock.events}. At-least-once delivery; consumers (order-service)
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

    @Value("${app.outbox.batch-size:100}")
    private int batchSize;

    @Value("${app.kafka.topic.catalog-stock-events:catalog.stock.events}")
    private String stockEventsTopic;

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
                kafkaTemplate.send(stockEventsTopic, event.getAggregateId(), integrationEvent.toEnvelopeJson())
                        .get(5, java.util.concurrent.TimeUnit.SECONDS);
                outboxEventRepository.markPublished(event.getId(), Instant.now());
                log.debug("Catalog outbox relay published {} for {}", event.getEventType(), event.getAggregateId());
            } catch (Exception e) {
                log.warn("Catalog outbox relay failed for event {} ({}): {}", event.getEventId(),
                        event.getEventType(), e.getMessage());
                return;
            }
        }
    }
}