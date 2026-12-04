package org.ledanbio.shop.order.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.order.client.CartClient;
import org.ledanbio.shop.order.client.CatalogClient;
import org.ledanbio.shop.order.kafka.domain.EventTypes;
import org.ledanbio.shop.order.kafka.outbox.OutboxEventPublisher;
import org.ledanbio.shop.order.mapper.OrderMapper;
import org.ledanbio.shop.order.model.dto.CreateOrderRequest;
import org.ledanbio.shop.order.model.dto.OrderResponse;
import org.ledanbio.shop.order.model.entity.Order;
import org.ledanbio.shop.order.model.entity.OrderItem;
import org.ledanbio.shop.order.model.enums.OrderStatus;
import org.ledanbio.shop.order.model.exception.BadRequestException;
import org.ledanbio.shop.order.model.exception.ResourceNotFoundException;
import org.ledanbio.shop.order.repository.OrderRepository;
import org.ledanbio.shop.order.security.AuthenticatedUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Order aggregate with the Kafka-based checkout saga (plan step 7).
 *
 * <p>Unlike the monolith, {@code createOrder} no longer touches the stock or
 * the cart synchronously. It persists the order (status NEW) with product
 * snapshots fetched from catalog-service, writes an
 * {@code OrderStockReserveRequested} event into the transactional outbox in
 * the same transaction, and returns immediately. The saga completes
 * asynchronously:</p>
 *
 * <pre>
 *   order-service: OrderStockReserveRequested  --(order.events)-->  catalog-service
 *   catalog-service: atomic reserve, StockReserved | StockReserveFailed --(catalog.stock.events)-->
 *   order-service: on StockReserved  -> confirm order (PAID) + clear cart
 *                  on StockReserveFailed -> cancel order, publish OrderCompensationRequested
 * </pre>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final CatalogClient catalogClient;
    private final CartClient cartClient;
    private final OrderMapper orderMapper;
    private final OutboxEventPublisher outboxEventPublisher;
    private final ObjectMapper objectMapper;

    @Transactional
    public Order createOrder(CreateOrderRequest request, AuthenticatedUser currentUser) {
        Order order = Order.builder()
                .userId(currentUser.id())
                .userEmail(currentUser.email())
                .items(new ArrayList<>())
                .status(OrderStatus.NEW)
                .deliveryAddress(request.getDeliveryAddress())
                .deliveryPhone(request.getDeliveryPhone())
                .paymentMethod(request.getPaymentMethod())
                .comment(request.getComment())
                .build();

        BigDecimal totalAmount = BigDecimal.ZERO;

        for (CreateOrderRequest.OrderItemDto itemDto : request.getItems()) {
            CatalogClient.ProductInfo product = catalogClient.findById(itemDto.getProductId());
            if (product == null) {
                throw new BadRequestException("Товар с ID " + itemDto.getProductId() + " не найден или недоступен");
            }
            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .productId(product.id())
                    .productNameSnapshot(product.name())
                    .productImageSnapshot(product.imageUrl())
                    .quantity(itemDto.getQuantity())
                    .snapshotPrice(product.price())
                    .build();

            order.getItems().add(orderItem);
            totalAmount = totalAmount.add(orderItem.getSubtotal());
        }

        order.setTotalAmount(totalAmount);
        Order savedOrder = orderRepository.save(order);

        // Transactional outbox: the reserve request commits atomically with the order.
        publishReserveRequest(savedOrder);

        return savedOrder;
    }

    /**
     * Pushes the saga forward: on {@code StockReserved} the order moves to PAID
     * and the cart is cleared (best-effort HTTP side effect).
     */
    @Transactional
    public void onStockReserved(String orderId) {
        Order order = requireOrder(Long.valueOf(orderId));
        if (order.getStatus() == OrderStatus.PAID) {
            log.info("Order {} already confirmed; ignoring duplicate StockReserved", orderId);
            return;
        }
        if (order.getStatus() != OrderStatus.NEW) {
            log.warn("Order {} is in status {}; StockReserved ignored", orderId, order.getStatus());
            return;
        }
        order.setStatus(OrderStatus.PAID);
        orderRepository.save(order);
        outboxEventPublisher.publish(EventTypes.ORDER_CONFIRMED, orderId, Map.of(
                "orderId", order.getId(),
                "userId", order.getUserId(),
                "totalAmount", order.getTotalAmount()
        ));
        cartClient.clearCart(order.getUserId());
        log.info("Checkout saga: order {} confirmed (PAID), cart cleared", orderId);
    }

    /**
     * Pushes the saga forward: on {@code StockReserveFailed} the order is
     * cancelled. No compensation event is emitted here: catalog-service already
     * released any partially reserved stock inside its own transaction and
     * published the failure; emitting a second compensation would double-release.
     */
    @Transactional
    public void onStockReserveFailed(String orderId, String reason) {
        Order order = requireOrder(Long.valueOf(orderId));
        if (order.getStatus() == OrderStatus.CANCELLED) {
            log.info("Order {} already cancelled; ignoring duplicate StockReserveFailed", orderId);
            return;
        }
        if (order.getStatus() != OrderStatus.NEW) {
            log.warn("Order {} is in status {}; StockReserveFailed ignored", orderId, order.getStatus());
            return;
        }
        order.setStatus(OrderStatus.CANCELLED);
        orderRepository.save(order);
        outboxEventPublisher.publish(EventTypes.ORDER_CANCELLED, orderId, Map.of(
                "orderId", order.getId(),
                "userId", order.getUserId(),
                "reason", reason
        ));
        log.info("Checkout saga: order {} failed stock reservation -> CANCELLED ({})", orderId, reason);
    }

    public List<Order> getUserOrders(Long userId) {
        return orderRepository.findByUserIdWithItems(userId);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getAllOrders(Pageable pageable) {
        return loadOrderPage(orderRepository.findIdsForAdmin(pageable));
    }

    @Transactional
    public Order updateStatus(Long orderId, OrderStatus status) {
        Order order = requireOrder(orderId);
        if (order.getStatus() == status || !order.getStatus().canTransitionTo(status)) {
            throw new BadRequestException("Недопустимый переход статуса: " +
                    order.getStatus() + " -> " + status);
        }
        order.setStatus(status);
        return orderRepository.save(order);
    }

    @Transactional
    public OrderResponse updateStatusResponse(Long orderId, OrderStatus status) {
        Order order = requireOrder(orderId);
        if (order.getStatus() == status || !order.getStatus().canTransitionTo(status)) {
            throw new BadRequestException("Недопустимый переход статуса: " +
                    order.getStatus() + " -> " + status);
        }
        order.setStatus(status);
        orderRepository.save(order);
        return getOrderForAdmin(orderId);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getMyOrders(Long userId, Pageable pageable) {
        return loadOrderPage(orderRepository.findIdsByUserId(userId, pageable));
    }

    private Page<OrderResponse> loadOrderPage(Page<Long> idPage) {
        if (idPage.isEmpty()) {
            return new PageImpl<>(List.of(), idPage.getPageable(), idPage.getTotalElements());
        }

        Map<Long, Order> ordersById = orderRepository
                .findAllWithItemsByIds(idPage.getContent())
                .stream()
                .collect(Collectors.toMap(Order::getId, Function.identity()));

        List<OrderResponse> content = idPage.getContent().stream()
                .map(ordersById::get)
                .filter(Objects::nonNull)
                .map(this::toResponse)
                .toList();

        return new PageImpl<>(content, idPage.getPageable(), idPage.getTotalElements());
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderForUser(Long orderId, Long userId) {
        Order order = orderRepository.findByIdWithItems(orderId)
                .filter(item -> Objects.equals(item.getUserId(), userId))
                .orElseThrow(() -> new ResourceNotFoundException("Заказ не найден"));
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderForAdmin(Long orderId) {
        return toResponse(orderRepository.findByIdWithItems(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Заказ не найден")));
    }

    /**
     * User-initiated cancellation. A NEW/PAID order can be cancelled; the stock
     * already reserved for it must be released, so a compensation is requested.
     */
    @Transactional
    public OrderResponse cancelOrder(Long orderId, Long userId) {
        Order order = orderRepository.findByIdWithItems(orderId)
                .filter(item -> Objects.equals(item.getUserId(), userId))
                .orElseThrow(() -> new ResourceNotFoundException("Заказ не найден"));

        if (order.getStatus() != OrderStatus.NEW && order.getStatus() != OrderStatus.PAID) {
            throw new BadRequestException("Заказ нельзя отменить в статусе " + order.getStatus());
        }

        order.setStatus(OrderStatus.CANCELLED);
        Order saved = orderRepository.save(order);

        List<Map<String, Object>> items = saved.getItems().stream()
                .map(item -> Map.<String, Object>of(
                        "productId", item.getProductId(),
                        "quantity", item.getQuantity()))
                .toList();
        outboxEventPublisher.publish(EventTypes.ORDER_COMPENSATION_REQUESTED, String.valueOf(saved.getId()), Map.of(
                "orderId", saved.getId(),
                "userId", saved.getUserId(),
                "items", items
        ));
        return toResponse(saved);
    }

    @Transactional
    public boolean hasDeliveredProduct(Long userId, Long productId, Long orderId) {
        return orderRepository.hasDeliveredProduct(orderId, userId, productId);
    }

    private Order requireOrder(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Заказ с ID " + orderId + " не найден"));
    }

    private void publishReserveRequest(Order order) {
        List<Map<String, Object>> items = order.getItems().stream()
                .map(item -> Map.<String, Object>of(
                        "productId", item.getProductId(),
                        "quantity", item.getQuantity()))
                .toList();
        outboxEventPublisher.publish(EventTypes.ORDER_STOCK_RESERVE_REQUESTED, String.valueOf(order.getId()), Map.of(
                "orderId", order.getId(),
                "userId", order.getUserId(),
                "items", items
        ));
    }

    public OrderResponse toResponse(Order order) {
        return orderMapper.toResponse(order);
    }
}