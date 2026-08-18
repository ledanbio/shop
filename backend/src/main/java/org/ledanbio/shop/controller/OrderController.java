package org.ledanbio.shop.controller;


import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.model.dto.CreateOrderRequest;
import org.ledanbio.shop.model.dto.OrderResponse;
import org.ledanbio.shop.model.entity.Order;
import org.ledanbio.shop.model.entity.User;
import org.ledanbio.shop.service.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Оформление и просмотр заказов пользователя")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @Operation(summary = "Создать заказ", description = "Проверяет остатки, фиксирует цены и очищает корзину")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Заказ создан и возвращён"),
            @ApiResponse(responseCode = "400", description = "Некорректные данные заказа")})
    public ResponseEntity<OrderResponse> createOrder(
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody CreateOrderRequest request) {
        Order order = orderService.createOrder(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.toResponse(order));
    }

    @GetMapping("/my")
    @Operation(summary = "Получить свои заказы", description = "Поддерживает page, size и sort")
    @ApiResponse(responseCode = "200", description = "Страница заказов успешно возвращена")
    public ResponseEntity<Page<OrderResponse>> getMyOrders(
            @AuthenticationPrincipal User currentUser, Pageable pageable) {
        return ResponseEntity.ok(orderService.getMyOrders(currentUser.getId(), pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить свой заказ по ID")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Заказ успешно возвращён"),
            @ApiResponse(responseCode = "404", description = "Заказ не найден")})
    public ResponseEntity<OrderResponse> getOrder(
            @PathVariable Long id, @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(orderService.getOrderForUser(id, currentUser.getId()));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Отменить свой заказ", description = "Доступно только для NEW и PAID")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Заказ отменён и возвращён"),
            @ApiResponse(responseCode = "400", description = "Заказ нельзя отменить в текущем статусе")})
    public ResponseEntity<OrderResponse> cancel(
            @PathVariable Long id, @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(orderService.cancelOrder(id, currentUser.getId()));
    }
}
