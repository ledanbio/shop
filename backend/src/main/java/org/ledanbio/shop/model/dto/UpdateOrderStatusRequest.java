package org.ledanbio.shop.model.dto;

import jakarta.validation.constraints.NotNull;
import org.ledanbio.shop.model.enums.OrderStatus;
import io.swagger.v3.oas.annotations.media.Schema;

public record UpdateOrderStatusRequest(
        @Schema(description = "Новый статус заказа", example = "PROCESSING", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "Статус заказа обязателен")
        OrderStatus status
) {}
