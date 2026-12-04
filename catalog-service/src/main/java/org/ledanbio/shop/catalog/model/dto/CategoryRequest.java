package org.ledanbio.shop.catalog.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;

@Schema(name = "CategoryRequest", description = "Данные категории")
public record CategoryRequest(
        @Schema(description = "Название категории", example = "Электроника", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Название категории обязательно")
        @Size(max = 100, message = "Название категории слишком длинное")
        String name,

        @Schema(description = "Описание категории", example = "Техника и аксессуары")
        @Size(max = 255, message = "Описание категории слишком длинное")
        String description,
        @Schema(description = "JSON-схема характеристик категории", example = "{\"fields\":{\"dpi\":{\"type\":\"integer\",\"required\":true}}}")
        Map<String, Object> attributeSchema
) {}
