package org.ledanbio.shop.catalog.model.dto;

import lombok.Builder;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;

@Builder
public record CategoryResponse(
        @Schema(description = "Идентификатор категории", example = "3")
        Long id,
        @Schema(description = "Название категории", example = "Электроника")
        String name,
        @Schema(description = "Описание категории")
        String description,
        @Schema(description = "Количество товаров", example = "25")
        Integer productCount,
        Map<String, Object> attributeSchema
) {}
