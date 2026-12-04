package org.ledanbio.shop.catalog.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Результат операции со стоком товара")
public record StockOperationResponse(
        @Schema(description = "ID товара", example = "1")
        Long productId,

        @Schema(description = "Успешность операции", example = "true")
        boolean success,

        @Schema(description = "Текущий доступный остаток товара", example = "8")
        Integer remainingStock,

        @Schema(description = "Сообщение", example = "Сток успешно зарезервирован")
        String message
) {}
