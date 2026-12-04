package org.ledanbio.shop.catalog.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Запрос на освобождение (возврат) стока товара")
public record StockReleaseRequest(
        @Schema(description = "ID товара", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "ID товара обязателен")
        Long productId,

        @Schema(description = "Количество для возврата", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "Количество обязательно")
        @Min(value = 1, message = "Количество должно быть не менее 1")
        Integer quantity
) {}
