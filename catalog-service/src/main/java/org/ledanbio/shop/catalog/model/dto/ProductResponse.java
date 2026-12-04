package org.ledanbio.shop.catalog.model.dto;

import lombok.Builder;

import java.math.BigDecimal;
import java.util.Map;
import io.swagger.v3.oas.annotations.media.Schema;


@Builder
public record ProductResponse(
        @Schema(description = "Идентификатор товара", example = "42")
        Long id,
        @Schema(description = "Название товара", example = "Ноутбук")
        String name,
        String sku,
        String slug,
        String brand,
        String model,
        String barcode,
        @Schema(description = "Описание товара")
        String description,
        @Schema(description = "Цена", example = "999.99")
        BigDecimal price,
        BigDecimal oldPrice,
        @Schema(description = "Остаток", example = "25")
        Integer stockQuantity,
        Integer lowStockThreshold,
        Integer weightGrams,
        Integer warrantyMonths,
        String countryOfOrigin,
        @Schema(description = "URL изображения")
        String imageUrl,
        @Schema(description = "Название категории", example = "Электроника")
        String categoryName, // Денормализуем для удобства фронтенда
        @Schema(description = "Активен ли товар", example = "true")
        Boolean isActive,
        Boolean isOnSale,
        Boolean isFeatured,
        Map<String, Object> attributes,
        @Schema(description = "Средний рейтинг по опубликованным отзывам", example = "4.75")
        BigDecimal ratingAverage,
        @Schema(description = "Точное количество опубликованных отзывов", example = "1562")
        Integer reviewsCount,
        @Schema(description = "Компактное отображение количества отзывов", example = "1.5k+")
        String reviewsCountLabel
) {
    public ProductResponse {
        if (reviewsCountLabel == null) reviewsCountLabel = formatReviewsCount(reviewsCount);
    }

    private static String formatReviewsCount(Integer count) {
        if (count == null || count <= 0) return "0";
        if (count < 1000) return String.valueOf(count);
        if (count < 10_000) return String.format(java.util.Locale.ROOT, "%.1fk+", count / 1000.0);
        return (count / 1000) + "k+";
    }
}
