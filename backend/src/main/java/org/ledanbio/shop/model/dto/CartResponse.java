package org.ledanbio.shop.model.dto;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

public record CartResponse(
        @Schema(description = "Позиции корзины")
        List<CartItemDto> items,
        @Schema(description = "Общее количество товаров", example = "3")
        int totalItems,
        @Schema(description = "Общая стоимость", example = "1999.98")
        BigDecimal totalAmount
) {
    public static CartResponse empty() {
        return new CartResponse(Collections.emptyList(), 0, BigDecimal.ZERO);
    }

    public record CartItemDto(
            @Schema(description = "Идентификатор товара", example = "42")
            Long productId,
            @Schema(description = "Название товара", example = "Ноутбук")
            String productName,
            @Schema(description = "URL изображения товара")
            String productImageUrl,
            @Schema(description = "Текущая цена", example = "999.99")
            BigDecimal currentPrice, // Цена на СЕГОДНЯ (для отображения в корзине)
            @Schema(description = "Количество", example = "2")
            Integer quantity,
            @Schema(description = "Стоимость позиции", example = "1999.98")
            BigDecimal subtotal
    ) {}
}
