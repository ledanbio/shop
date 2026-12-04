package org.ledanbio.shop.order.kafka.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.order.kafka.domain.IntegrationEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Polling outbox relay (plan step 7). Instead of Debezium CDC, this scheduler
 * polls the {@code shop_orders.outbox_events} table for unpublished rows and
 * forwards them to Kafka. A row is only marked published after a successful
 * send, giving at-least-once delivery; consumers must be idempotent.
 *
 * <p>To avoid a duplicate-event gap between the Kafka offset commit and the
 * {@code published_at} write, sends are synchronous ({@code get()}).</p>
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

    @Value("${app.kafka.topic.order-events:order.events}")
    private String orderEventsTopic;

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
                kafkaTemplate.send(orderEventsTopic, event.getAggregateId(), integrationEvent.toEnvelopeJson())
                        .get(5, java.util.concurrent.TimeUnit.SECONDS);
                outboxEventRepository.markPublished(event.getId(), Instant.now());
                log.debug("Outbox relay published {} for {}", event.getEventType(), event.getAggregateId());
            } catch (Exception e) {
                // Leave the row unpublished; the next poll retries.
                log.warn("Outbox relay failed for event {} ({}): {}", event.getEventId(),
                        event.getEventType(), e.getMessage());
                return;
            }
        }
    }
}