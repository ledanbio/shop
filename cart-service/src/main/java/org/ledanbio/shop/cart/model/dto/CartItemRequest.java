package org.ledanbio.shop.cart.model.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartItemRequest {

    @Schema(description = "Идентификатор товара", example = "42", minimum = "1")
    @NotNull(message = "ID товара обязателен")
    @Positive(message = "ID товара должен быть положительным")
    private Long productId;

    @Schema(description = "Количество товара", example = "2", minimum = "1", maximum = "10000")
    @NotNull(message = "Количество обязательно")
    @Min(value = 1, message = "Количество должно быть не менее 1")
    @jakarta.validation.constraints.Max(value = 10000, message = "Слишком большое количество")
    private Integer quantity;
}