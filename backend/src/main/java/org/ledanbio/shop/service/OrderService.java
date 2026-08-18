package org.ledanbio.shop.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.ledanbio.shop.handler.exception.InsufficientStockException;
import org.ledanbio.shop.handler.exception.ResourceNotFoundException;
import org.ledanbio.shop.handler.exception.BadRequestException;
import org.ledanbio.shop.model.dto.CreateOrderRequest;
import org.ledanbio.shop.model.dto.OrderResponse;
import org.ledanbio.shop.mapper.OrderMapper;
import org.ledanbio.shop.model.entity.Order;
import org.ledanbio.shop.model.entity.OrderItem;
import org.ledanbio.shop.model.entity.Product;
import org.ledanbio.shop.model.entity.User;
import org.ledanbio.shop.model.enums.OrderStatus;
import org.ledanbio.shop.repository.OrderRepository;
import org.ledanbio.shop.repository.ProductRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserDetailsService userDetailsService;
    private final CartService cartService;
    private final OrderMapper orderMapper;



    @Transactional
    public Order createOrder(CreateOrderRequest request, User currentUser) {
        Order order = Order.builder()
                .user(currentUser)
                .items(new ArrayList<>())
                .status(OrderStatus.NEW)
                .deliveryAddress(request.getDeliveryAddress())
                .deliveryPhone(request.getDeliveryPhone())
                .paymentMethod(request.getPaymentMethod())
                .comment(request.getComment())
                .build();

        BigDecimal totalAmount = BigDecimal.ZERO;

        for (CreateOrderRequest.OrderItemDto itemDto : request.getItems()) {
            Product product = productRepository.findActiveById(itemDto.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Товар с ID " + itemDto.getProductId() + " не найден или удален"));

            int updatedRows = productRepository.decrementStock(product.getId(), itemDto.getQuantity());
            if (updatedRows == 0) {
                throw new InsufficientStockException("Недостаточно товара: " + product.getName());
            }

            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .product(product)                  // Ссылка для имени/фото
                    .productNameSnapshot(product.getName())
                    .productImageSnapshot(product.getImageUrl())
                    .quantity(itemDto.getQuantity())
                    .snapshotPrice(product.getPrice()) // 🔑 ФИКСИРУЕМ ЦЕНУ
                    .build();

            order.getItems().add(orderItem);
            totalAmount = totalAmount.add(orderItem.getSubtotal());
        }

        order.setTotalAmount(totalAmount);
        Order savedOrder = orderRepository.save(order);
        cartService.clearCart(currentUser.getId());
        return savedOrder;
    }


    public List<Order> getUserOrders(Long userId) {
        return orderRepository.findByUserIdWithItemsAndProducts(userId);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getAllOrders(Pageable pageable) {
        return loadOrderPage(orderRepository.findIdsForAdmin(pageable));
    }

    @Transactional
    public Order updateStatus(Long orderId, OrderStatus status) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Заказ с ID " + orderId + " не найден"));
        if (order.getStatus() == status || !order.getStatus().canTransitionTo(status)) {
            throw new BadRequestException("Недопустимый переход статуса: " +
                    order.getStatus() + " -> " + status);
        }
        order.setStatus(status);
        return orderRepository.save(order);
    }

    @Transactional
    public OrderResponse updateStatusResponse(Long orderId, OrderStatus status) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Заказ с ID " + orderId + " не найден"));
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
                .findAllWithItemsAndProductsByIds(idPage.getContent())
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
        Order order = orderRepository.findByIdWithItemsAndProducts(orderId)
                .filter(item -> Objects.equals(item.getUser().getId(), userId))
                .orElseThrow(() -> new ResourceNotFoundException("Заказ не найден"));
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderForAdmin(Long orderId) {
        return toResponse(orderRepository.findByIdWithItemsAndProducts(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Заказ не найден")));
    }

    @Transactional
    public OrderResponse cancelOrder(Long orderId, Long userId) {
        Order order = orderRepository.findByIdWithItemsAndProducts(orderId)
                .filter(item -> Objects.equals(item.getUser().getId(), userId))
                .orElseThrow(() -> new ResourceNotFoundException("Заказ не найден"));

        if (order.getStatus() != OrderStatus.NEW && order.getStatus() != OrderStatus.PAID) {
            throw new BadRequestException("Заказ нельзя отменить в статусе " + order.getStatus());
        }

        for (OrderItem item : order.getItems()) {
            productRepository.incrementStock(item.getProduct().getId(), item.getQuantity());
        }
        order.setStatus(OrderStatus.CANCELLED);
        return toResponse(orderRepository.save(order));
    }

    public OrderResponse toResponse(Order order) {
        return orderMapper.toResponse(order);
    }

    public List<Order> getMyOrders() {
        String email = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        UserDetails userDetails = userDetailsService.loadUserByUsername(email);
        Long userId = ((User) userDetails).getId();

        return orderRepository.findByUserIdWithItemsAndProducts(userId);
    }
}
