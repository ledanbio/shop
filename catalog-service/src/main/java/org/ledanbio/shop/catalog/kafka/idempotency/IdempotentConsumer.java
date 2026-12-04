package org.ledanbio.shop.catalog.kafka.idempotency;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Makes Kafka consumers idempotent (plan step 7): the dedup marker is written
 * in the same transaction as the business change, so a rollback retries the
 * event and a commit skips a duplicate redelivery.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IdempotentConsumer {

    private final ConsumedEventRepository consumedEventRepository;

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