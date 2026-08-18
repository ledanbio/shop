package org.ledanbio.shop.model.dto;

import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

public record OrderItemResponse(
        @Schema(description = "Идентификатор товара", example = "42")
        Long productId,
        @Schema(description = "Название товара", example = "Ноутбук")
        String productName,       // Берется из Product
        @Schema(description = "URL изображения товара")
        String productImageUrl,   // Берется из Product
        @Schema(description = "Цена товара на момент заказа", example = "999.99")
        BigDecimal snapshotPrice, // Историческая цена
        @Schema(description = "Количество", example = "2")
        Integer quantity,
        @Schema(description = "Стоимость позиции", example = "1999.98")
        BigDecimal subtotal       // snapshotPrice * quantity
) {}
