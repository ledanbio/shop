package org.ledanbio.shop.catalog.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(name = "ProductFilterRequest", description = "Параметры фильтрации каталога")
public class ProductFilterRequest {
    @Schema(description = "Поиск по названию", example = "ноутбук")
    @Size(max = 100, message = "Поисковый запрос слишком длинный")
    private String search;

    @Schema(description = "Фильтр JSONB-атрибута в формате key:value", example = "connection:WIRELESS")
    @Size(max = 100, message = "Фильтр атрибута слишком длинный")
    private String attribute;

    @Schema(description = "Бренды через запятую", example = "Logitech,Razer")
    @Size(max = 500, message = "Список брендов слишком длинный")
    private String brands;

    @Schema(description = "ID категории", example = "3", minimum = "1")
    @Positive(message = "ID категории должен быть положительным")
    private Long categoryId;

    @Schema(description = "Минимальная цена", example = "100.00", minimum = "0")
    @DecimalMin(value = "0.0", message = "Цена не может быть отрицательной")
    private BigDecimal minPrice;

    @Schema(description = "Максимальная цена", example = "5000.00", minimum = "0")
    @DecimalMin(value = "0.0", message = "Цена не может быть отрицательной")
    private BigDecimal maxPrice;

    @Schema(description = "Сортировка", allowableValues = {"price_asc", "price_desc", "name", "created_at"})
    private String sortBy;

    @Schema(description = "Номер страницы", example = "0", minimum = "0", defaultValue = "0")
    @Min(value = 0, message = "Номер страницы не может быть отрицательным")
    private int page = 0;

    @Schema(description = "Размер страницы", example = "12", minimum = "1", maximum = "100", defaultValue = "12")
    @Min(value = 1, message = "Размер страницы должен быть положительным")
    @Max(value = 100, message = "Размер страницы не может быть больше 100")
    private int size = 12;
}
