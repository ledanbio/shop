package org.ledanbio.shop.catalog.kafka.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.catalog.kafka.domain.EventTypes;
import org.ledanbio.shop.catalog.kafka.idempotency.IdempotentConsumer;
import org.ledanbio.shop.catalog.model.exception.InsufficientStockException;
import org.ledanbio.shop.catalog.service.StockSagaService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumes {@code order.events} (producer: order-service) and performs the
 * catalog-side steps of the checkout saga (plan step 7).
 *
 * <p>Idempotency is delegated to the saga services:</p>
 * <ul>
 *   <li>{@link StockSagaService#attemptReserve} runs in its own transaction and
 *       records the marker with the committed StockReserved event;</li>
 *   <li>on {@link InsufficientStockException} the whole reserve tx rolled back,
 *       and {@link StockFailurePublisher} records the marker together with
 *       StockReserveFailed in a fresh transaction;</li>
 *   <li>{@link StockSagaService#releaseForOrder} is invoked inside the consumer
 *       marker transaction, so a duplicate redelivery is skipped.</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventConsumer {

    public static final String CONSUMER_NAME = "catalog-service.order-events";

    private final StockSagaService stockSagaService;
    private final StockFailurePublisher stockFailurePublisher;
    private final IdempotentConsumer idempotentConsumer;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "${app.kafka.topic.order-events:order.events}",
            groupId = "catalog-service", containerFactory = "kafkaListenerContainerFactory")
    @org.springframework.transaction.annotation.Transactional
    public void onOrderEvent(String envelopeJson) {
        JsonNode envelope;
        try {
            envelope = objectMapper.readTree(envelopeJson);
        } catch (Exception e) {
            log.error("Malformed order event, cannot parse: {}", envelopeJson, e);
            throw new IllegalStateException("Cannot parse order event envelope", e);
        }

        int schemaVersion = envelope.path("schemaVersion").asInt(1);
        if (schemaVersion != 1) {
            throw new IllegalArgumentException("Unsupported order event schema version: " + schemaVersion);
        }
        String eventId = envelope.path("eventId").asText();
        String eventType = envelope.path("eventType").asText();
        String aggregateId = envelope.path("aggregateId").asText(null);
        JsonNode payload = envelope.path("payload");

        switch (eventType) {
            case EventTypes.ORDER_STOCK_RESERVE_REQUESTED -> {
                try {
                    stockSagaService.attemptReserve(CONSUMER_NAME, eventId, aggregateId, payload);
                    log.info("Saga: OrderStockReserveRequested applied for order {}", aggregateId);
                } catch (InsufficientStockException e) {
                    // Reserve transaction fully rolled back (no partial reservation).
                    stockFailurePublisher.publishReserveFailed(CONSUMER_NAME, eventId, aggregateId, e.getMessage());
                }
            }
            case EventTypes.ORDER_COMPENSATION_REQUESTED -> {
                boolean processed = idempotentConsumer.process(CONSUMER_NAME, eventId,
                        () -> stockSagaService.releaseForOrder(CONSUMER_NAME, eventId, aggregateId, payload));
                log.info("Saga: OrderCompensationRequested for order {} {}", aggregateId,
                        processed ? "applied" : "already processed");
            }
            case EventTypes.ORDER_CREATED, EventTypes.ORDER_CONFIRMED, EventTypes.ORDER_CANCELLED ->
                    log.debug("Order event {} for {} ignored by catalog", eventType, aggregateId);
            default -> log.warn("Unknown order event type: {}", eventType);
        }
    }
}
