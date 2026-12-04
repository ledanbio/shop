package org.ledanbio.shop.catalog.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.Map;

@Schema(name = "ProductRequest", description = "Данные товара для создания или изменения")
public record ProductRequest(
        @Schema(description = "Название", example = "Ноутбук", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Название товара обязательно")
        @Size(max = 255, message = "Название товара слишком длинное")
        String name,

        @Schema(description = "Уникальный артикул", example = "LOGI-MX3S-BLK")
        @NotBlank @Size(max = 100) String sku,

        @Schema(description = "URL slug", example = "logitech-mx-master-3s-black")
        @NotBlank @Size(max = 255) String slug,

        @Schema(description = "Бренд", example = "Logitech")
        @Size(max = 100) String brand,

        @Schema(description = "Модель", example = "MX Master 3S")
        @Size(max = 150) String model,

        @Schema(description = "Штрихкод", example = "5099206103728")
        @Size(max = 50) String barcode,

        @Schema(description = "Описание", example = "Рабочий ноутбук")
        @Size(max = 5000, message = "Описание товара слишком длинное")
        String description,

        @Schema(description = "Цена", example = "999.99", minimum = "0.01")
        @NotNull(message = "Цена обязательна")
        @DecimalMin(value = "0.01", message = "Цена должна быть больше нуля")
        BigDecimal price,

        @Schema(description = "Старая цена", example = "9999.99")
        @DecimalMin("0.01") BigDecimal oldPrice,

        @Schema(description = "Остаток", example = "25", minimum = "0", maximum = "1000000")
        @NotNull(message = "Остаток обязателен")
        @Min(value = 0, message = "Остаток не может быть отрицательным")
        @Max(value = 1000000, message = "Слишком большой остаток")
        Integer stockQuantity,

        @Schema(description = "Порог низкого остатка", example = "5")
        @Min(0) @Max(1000000) Integer lowStockThreshold,

        @Schema(description = "Вес в граммах", example = "141")
        @Min(0) Integer weightGrams,

        @Schema(description = "Гарантия в месяцах", example = "24")
        @Min(0) Integer warrantyMonths,

        @Schema(description = "Страна производства", example = "China")
        @Size(max = 100) String countryOfOrigin,

        @Schema(description = "ID категории", example = "3", minimum = "1")
        @NotNull(message = "Категория обязательна")
        @Positive(message = "ID категории должен быть положительным")
        Long categoryId,

        @Schema(description = "Активен ли товар", example = "true", defaultValue = "true")
        Boolean isActive,

        @Schema(description = "Товар участвует в акции", example = "true")
        Boolean isOnSale,

        @Schema(description = "Показывать в рекомендованных товарах", example = "false")
        Boolean isFeatured,

        @Schema(description = "Категорийные характеристики", example = "{\"dpi\":16000,\"polling_rate\":1000}")
        Map<String, Object> attributes
) {}
