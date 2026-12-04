package org.ledanbio.shop.order.kafka.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.order.kafka.domain.EventTypes;
import org.ledanbio.shop.order.kafka.idempotency.IdempotentConsumer;
import org.ledanbio.shop.order.service.OrderService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consumes {@code catalog.stock.events} (producer: catalog-service) and drives
 * the order-service side of the checkout saga (plan step 7).
 *
 * <p>The whole handler (dedup marker + status change) runs in one transaction;
 * {@link IdempotentConsumer} guarantees exactly-once semantics over the
 * at-least-once Kafka delivery.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StockEventConsumer {

    public static final String CONSUMER_NAME = "order-service.stock-events";

    private final OrderService orderService;
    private final IdempotentConsumer idempotentConsumer;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "${app.kafka.topic.catalog-stock-events:catalog.stock.events}",
            groupId = "order-service", containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void onStockEvent(String envelopeJson) {
        JsonNode envelope;
        try {
            envelope = objectMapper.readTree(envelopeJson);
        } catch (Exception e) {
            log.error("Malformed catalog stock event, cannot parse: {}", envelopeJson, e);
            throw new IllegalStateException("Cannot parse catalog stock event", e);
        }

        int schemaVersion = envelope.path("schemaVersion").asInt(1);
        if (schemaVersion != 1) {
            throw new IllegalArgumentException("Unsupported catalog stock event schema version: " + schemaVersion);
        }
        String eventId = envelope.path("eventId").asText();
        String eventType = envelope.path("eventType").asText();
        String aggregateId = envelope.path("aggregateId").asText(null);
        JsonNode payload = envelope.path("payload");

        switch (eventType) {
            case EventTypes.STOCK_RESERVED -> {
                boolean processed = idempotentConsumer.process(CONSUMER_NAME, eventId,
                        () -> orderService.onStockReserved(aggregateId));
                log.info("Saga: StockReserved for order {} {}", aggregateId,
                        processed ? "applied" : "already processed");
            }
            case EventTypes.STOCK_RESERVE_FAILED -> {
                String reason = payload.has("reason")
                        ? payload.path("reason").asText("stock unavailable")
                        : "stock unavailable";
                boolean processed = idempotentConsumer.process(CONSUMER_NAME, eventId,
                        () -> orderService.onStockReserveFailed(aggregateId, reason));
                log.info("Saga: StockReserveFailed for order {} {}", aggregateId,
                        processed ? "applied" : "already processed");
            }
            case EventTypes.STOCK_RELEASED -> log.info("Saga: stock released for order {}", aggregateId);
            default -> log.warn("Unknown catalog stock event type: {}", eventType);
        }
    }
}
