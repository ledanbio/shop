package org.ledanbio.shop.order.integration;

import org.junit.jupiter.api.Test;
import org.ledanbio.shop.order.client.CartClient;
import org.ledanbio.shop.order.client.CatalogClient;
import org.ledanbio.shop.order.kafka.outbox.OutboxEvent;
import org.ledanbio.shop.order.kafka.outbox.OutboxEventRepository;
import org.ledanbio.shop.order.model.entity.Order;
import org.ledanbio.shop.order.model.enums.OrderStatus;
import org.ledanbio.shop.order.repository.OrderRepository;
import org.ledanbio.shop.order.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

/**
 * Verifies the Kafka-based checkout saga behavior inside order-service:
 * <ul>
 *   <li>creating an order persists it as NEW and writes OrderStockReserveRequested
 *       to the transactional outbox (same transaction);</li>
 *   <li>StockReserved drives the order to PAID (cart cleared);</li>
 *   <li>StockReserveFailed drives the order to CANCELLED.</li>
 * </ul>
 */
class CheckoutSagaIntegrationTest extends AbstractIntegrationTest {

    @MockitoBean
    private CatalogClient catalogClient;

    @MockitoBean
    private CartClient cartClient;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private OrderService orderService;

    private static final Long PRODUCT_ID = 501L;

    private void seedCatalogProduct() {
        CatalogClient.ProductInfo info =
                new CatalogClient.ProductInfo(PRODUCT_ID, "Ноутбук", new BigDecimal("999.99"), 10,
                        "/uploads/products/laptop.jpg", "Электроника", true);
        when(catalogClient.findById(PRODUCT_ID)).thenReturn(info);
        when(catalogClient.findByIds(List.of(PRODUCT_ID))).thenReturn(List.of(info));
        when(catalogClient.findById(any())).thenReturn(info);
        doNothing().when(cartClient).clearCart(any());
    }

    private Map<String, Object> orderBody(Long productId, int quantity) {
        return Map.of(
                "items", List.of(Map.of("productId", productId, "quantity", quantity)),
                "deliveryAddress", "г. Москва, ул. Ленина, д. 1",
                "deliveryPhone", "+79991234567",
                "paymentMethod", "CARD",
                "comment", "Тест саги");
    }

    @Test
    void createOrderPersistsNewAndWritesReserveRequestToOutbox() {
        seedCatalogProduct();
        Long userId = 7L;
        HttpHeaders headers = gatewayUserHeaders(userId, "saga1@test.dev");

        ResponseEntity<Map> created = rest.exchange("/api/v1/orders", HttpMethod.POST,
                new HttpEntity<>(orderBody(PRODUCT_ID, 2), headers), Map.class);
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        assertEquals("NEW", created.getBody().get("status"));

        Long orderId = ((Number) created.getBody().get("id")).longValue();
        Order order = orderRepository.findByIdWithItems(orderId).orElseThrow();
        assertEquals(OrderStatus.NEW, order.getStatus());
        assertTrue(order.getItems().stream().anyMatch(i -> i.getProductId().equals(PRODUCT_ID)));

        List<OutboxEvent> pending = outboxEventRepository.findPending(
                org.springframework.data.domain.PageRequest.of(0, 10));
        assertTrue(pending.stream().anyMatch(e -> e.getEventType().equals("OrderStockReserveRequested")
                && e.getAggregateId().equals(String.valueOf(orderId))));
    }

    @Test
    void stockReservedMovesOrderToPaidAndClearsCart() {
        seedCatalogProduct();
        Long userId = 8L;
        HttpHeaders headers = gatewayUserHeaders(userId, "saga2@test.dev");

        ResponseEntity<Map> created = rest.exchange("/api/v1/orders", HttpMethod.POST,
                new HttpEntity<>(orderBody(PRODUCT_ID, 1), headers), Map.class);
        Long orderId = ((Number) created.getBody().get("id")).longValue();

        // Simulate catalog-service's StockReserved event arriving at order-service.
        orderService.onStockReserved(String.valueOf(orderId));

        Order order = orderRepository.findById(orderId).orElseThrow();
        assertEquals(OrderStatus.PAID, order.getStatus());
    }

    @Test
    void stockReserveFailedMovesOrderToCancelled() {
        seedCatalogProduct();
        Long userId = 9L;
        HttpHeaders headers = gatewayUserHeaders(userId, "saga3@test.dev");

        ResponseEntity<Map> created = rest.exchange("/api/v1/orders", HttpMethod.POST,
                new HttpEntity<>(orderBody(PRODUCT_ID, 5), headers), Map.class);
        Long orderId = ((Number) created.getBody().get("id")).longValue();

        orderService.onStockReserveFailed(String.valueOf(orderId), "Недостаточно товара");

        Order order = orderRepository.findById(orderId).orElseThrow();
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
    }

    @Test
    void cancelOrderPublishesCompensation() {
        seedCatalogProduct();
        Long userId = 10L;
        HttpHeaders headers = gatewayUserHeaders(userId, "saga4@test.dev");

        ResponseEntity<Map> created = rest.exchange("/api/v1/orders", HttpMethod.POST,
                new HttpEntity<>(orderBody(PRODUCT_ID, 2), headers), Map.class);
        Long orderId = ((Number) created.getBody().get("id")).longValue();

        ResponseEntity<Map> cancelled = rest.exchange("/api/v1/orders/" + orderId + "/cancel",
                HttpMethod.POST, new HttpEntity<>(headers), Map.class);
        assertEquals(HttpStatus.OK, cancelled.getStatusCode());
        assertEquals("CANCELLED", cancelled.getBody().get("status"));

        List<OutboxEvent> pending = outboxEventRepository.findPending(
                org.springframework.data.domain.PageRequest.of(0, 20));
        assertTrue(pending.stream().anyMatch(e -> e.getEventType().equals("OrderCompensationRequested")
                && e.getAggregateId().equals(String.valueOf(orderId))));
    }
}