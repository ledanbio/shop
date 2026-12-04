package org.ledanbio.shop.order.model.dto;

import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

public record OrderItemResponse(
        @Schema(description = "Идентификатор товара", example = "42")
        Long productId,
        @Schema(description = "Название товара", example = "Ноутбук")
        String productName,
        @Schema(description = "URL изображения товара")
        String productImageUrl,
        @Schema(description = "Цена товара на момент заказа", example = "999.99")
        BigDecimal snapshotPrice,
        @Schema(description = "Количество", example = "2")
        Integer quantity,
        @Schema(description = "Стоимость позиции", example = "1999.98")
        BigDecimal subtotal
) {}