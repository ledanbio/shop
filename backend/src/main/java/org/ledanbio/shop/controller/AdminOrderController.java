package org.ledanbio.shop.controller;

import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.model.dto.UpdateOrderStatusRequest;
import org.ledanbio.shop.model.dto.OrderResponse;
import org.ledanbio.shop.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;


@RestController
@RequestMapping("/api/v1/admin/orders")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin orders", description = "Управление заказами для администратора")
public class AdminOrderController {

    private final OrderService orderService;

    @GetMapping
    @Operation(summary = "Получить все заказы")
    @ApiResponse(responseCode = "200", description = "Страница заказов успешно возвращена")
    public Page<OrderResponse> getAll(Pageable pageable) {
        return orderService.getAllOrders(pageable);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Изменить статус заказа")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Статус изменён, заказ возвращён"),
            @ApiResponse(responseCode = "400", description = "Недопустимый переход статуса")})
    public ResponseEntity<OrderResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request) {
        return ResponseEntity.ok(orderService.updateStatusResponse(id, request.status()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить заказ администратора")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Заказ успешно возвращён"),
            @ApiResponse(responseCode = "404", description = "Заказ не найден")})
    public ResponseEntity<OrderResponse> getOne(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.getOrderForAdmin(id));
    }
}
