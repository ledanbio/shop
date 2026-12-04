package org.ledanbio.shop.catalog.kafka.consumer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.catalog.kafka.domain.EventTypes;
import org.ledanbio.shop.catalog.kafka.idempotency.ConsumedEvent;
import org.ledanbio.shop.catalog.kafka.idempotency.ConsumedEventRepository;
import org.ledanbio.shop.catalog.kafka.outbox.OutboxEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * Publishes {@code StockReserveFailed} in a NEW transaction after the reserve
 * transaction rolled back. The idempotency marker is recorded together with the
 * failure event so a Kafka redelivery does not re-attempt (and re-fail) the
 * reserve; it is idempotent because the unique marker constraint makes the
 * second {@code publishReserveFailed} a no-op.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StockFailurePublisher {

    private final OutboxEventPublisher outboxEventPublisher;
    private final ConsumedEventRepository consumedEventRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void publishReserveFailed(String consumer, String eventId, String orderId, String reason) {
        if (consumedEventRepository.existsByEventIdAndConsumer(eventId, consumer)) {
            log.info("StockReserveFailed for event {} already processed; skipping", eventId);
            return;
        }
        outboxEventPublisher.publish(EventTypes.STOCK_RESERVE_FAILED, orderId, Map.of(
                "orderId", orderId,
                "reason", reason
        ));
        consumedEventRepository.save(ConsumedEvent.builder()
                .eventId(eventId)
                .consumer(consumer)
                .build());
        log.info("Saga: StockReserveFailed published for order {} ({})", orderId, reason);
    }
}