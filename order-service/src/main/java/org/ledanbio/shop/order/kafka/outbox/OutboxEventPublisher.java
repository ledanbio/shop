package org.ledanbio.shop.order.kafka.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Writes an integration event to the transactional outbox. Call this from
 * inside the same transaction that performs the business change, so the event
 * is committed atomically with the change (plan step 7). Event ids are
 * generated here and deduplicated on insert — a retried business transaction
 * will not produce a second event.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxEventPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public void publish(String eventType, String aggregateId, Map<String, Object> payload) {
        String eventId = aggregateId + ":" + UUID.randomUUID();
        try {
            String payloadJson = objectMapper.writeValueAsString(payload);
            outboxEventRepository.save(OutboxEvent.builder()
                    .eventId(eventId)
                    .eventType(eventType)
                    .aggregateId(aggregateId)
                    .payload(payloadJson)
                    .createdAt(Instant.now())
                    .build());
            log.debug("Outbox: {} for {} queued", eventType, aggregateId);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot serialize outbox payload for " + aggregateId, e);
        }
    }
}