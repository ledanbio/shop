package org.ledanbio.shop.order.model.dto;

import org.ledanbio.shop.order.model.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

public record OrderResponse(
        @Schema(description = "Идентификатор заказа", example = "1001")
        Long id,
        @Schema(description = "Идентификатор пользователя", example = "1")
        Long userId,
        @Schema(description = "Email пользователя", example = "user@example.com")
        String userEmail,
        @Schema(description = "Итоговая сумма", example = "1999.98")
        BigDecimal totalAmount,
        @Schema(description = "Статус заказа", example = "NEW")
        OrderStatus status,
        @Schema(description = "Дата создания")
        LocalDateTime createdAt,
        @Schema(description = "Адрес доставки")
        String deliveryAddress,
        @Schema(description = "Телефон доставки")
        String deliveryPhone,
        @Schema(description = "Способ оплаты", example = "CARD")
        String paymentMethod,
        @Schema(description = "Комментарий")
        String comment,
        @Schema(description = "Позиции заказа")
        List<OrderItemResponse> items
) {}