package org.ledanbio.shop.order.kafka.idempotency;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Makes Kafka consumers idempotent (plan step 7). {@link #process} runs the
 * business action and then records the {@code eventId} marker in the SAME
 * transaction, so:
 *
 * <ul>
 *   <li>if the business change commits, the marker commits with it — a Kafka
 *       redelivery (at-least-once) is skipped via the unique constraint;</li>
 *   <li>if the business change rolls back, the marker is not persisted and the
 *       event is reprocessed on the next delivery.</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IdempotentConsumer {

    private final ConsumedEventRepository consumedEventRepository;

    /**
     * @return {@code true} if the event was processed now (marker inserted),
     *         {@code false} if it was already processed. Must be called within
     *         an active transaction.
     */
    public boolean process(String consumer, String eventId, Runnable action) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("IdempotentConsumer.process must run inside a transaction");
        }
        if (consumedEventRepository.existsByEventIdAndConsumer(eventId, consumer)) {
            log.info("Event {} already processed by {}; skipping", eventId, consumer);
            return false;
        }
        action.run();
        consumedEventRepository.save(ConsumedEvent.builder()
                .eventId(eventId)
                .consumer(consumer)
                .build());
        return true;
    }
}