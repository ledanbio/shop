package org.ledanbio.shop.catalog.service;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.catalog.kafka.domain.EventTypes;
import org.ledanbio.shop.catalog.kafka.idempotency.ConsumedEvent;
import org.ledanbio.shop.catalog.kafka.idempotency.ConsumedEventRepository;
import org.ledanbio.shop.catalog.kafka.ledger.StockReservation;
import org.ledanbio.shop.catalog.kafka.ledger.StockReservationRepository;
import org.ledanbio.shop.catalog.kafka.outbox.OutboxEventPublisher;
import org.ledanbio.shop.catalog.model.exception.InsufficientStockException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * Catalog-side steps of the checkout saga (plan step 7).
 *
 * <p>{@link #attemptReserve} reserves stock for all items of an order and runs
 * in a <b>new transaction</b> (REQUIRES_NEW), so the whole reservation is
 * all-or-nothing: a bulk update decrementing stock for an early line is rolled
 * back if a later line has insufficient stock. On success the
 * {@code StockReserved} event and the idempotency marker are written in the
 * same transaction. On {@link InsufficientStockException} the caller publishes
 * {@code StockReserveFailed} (with the marker) in a separate transaction after
 * the reserve transaction has fully rolled back.</p>
 *
 * <p>{@link #releaseForOrder} releases the exact reserved quantities and
 * publishes {@code StockReleased}.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StockSagaService {

    private final ProductAccessService productAccessService;
    private final StockReservationRepository stockReservationRepository;
    private final OutboxEventPublisher outboxEventPublisher;
    private final ConsumedEventRepository consumedEventRepository;

    /**
     * Handles {@code OrderStockReserveRequested}. Runs in a new transaction:
     * either every line is reserved (and StockReserved + marker committed) or
     * nothing is (the exception propagates and everything rolls back).
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void attemptReserve(String consumer, String eventId, String orderId, JsonNode payload) {
        if (consumedEventRepository.existsByEventIdAndConsumer(eventId, consumer)) {
            log.info("OrderStockReserveRequested {} already processed by {}; skipping", eventId, consumer);
            return;
        }

        Long orderIdLong = Long.valueOf(orderId);
        JsonNode items = payload.path("items");
        if (!items.isArray() || items.isEmpty()) {
            throw new IllegalArgumentException("OrderStockReserveRequested without items: " + orderId);
        }

        // Atomic reserve per line; throws on insufficient stock and rolls back the TX.
        for (JsonNode item : items) {
            Long productId = item.path("productId").asLong();
            int quantity = item.path("quantity").asInt();
            productAccessService.reserveStock(productId, quantity);
        }

        // Ledger for precise compensation.
        for (JsonNode item : items) {
            stockReservationRepository.save(StockReservation.builder()
                    .orderId(orderIdLong)
                    .productId(item.path("productId").asLong())
                    .quantity(item.path("quantity").asInt())
                    .build());
        }

        outboxEventPublisher.publish(EventTypes.STOCK_RESERVED, orderId, Map.of(
                "orderId", orderIdLong,
                "items", items
        ));

        consumedEventRepository.save(ConsumedEvent.builder()
                .eventId(eventId)
                .consumer(consumer)
                .build());

        log.info("Saga: stock reserved for order {}", orderId);
    }

    /**
     * Handles {@code OrderCompensationRequested} (order cancelled): release the
     * reserved stock and publish {@code StockReleased}.
     */
    @Transactional
    public void releaseForOrder(String consumer, String eventId, String orderId, JsonNode payload) {
        Long orderIdLong = Long.valueOf(orderId);
        JsonNode items = payload.path("items");
        if (items.isArray() && !items.isEmpty()) {
            for (JsonNode item : items) {
                Long productId = item.path("productId").asLong();
                int quantity = item.path("quantity").asInt();
                productAccessService.releaseStock(productId, quantity);
            }
        } else {
            // Fallback to the ledger when the payload carries no items.
            for (StockReservation reservation : stockReservationRepository.findByOrderId(orderIdLong)) {
                productAccessService.releaseStock(reservation.getProductId(), reservation.getQuantity());
            }
        }
        stockReservationRepository.deleteAll(stockReservationRepository.findByOrderId(orderIdLong));

        outboxEventPublisher.publish(EventTypes.STOCK_RELEASED, orderId, Map.of(
                "orderId", orderIdLong,
                "released", true
        ));
        log.info("Saga: stock released for order {}", orderId);
    }
}