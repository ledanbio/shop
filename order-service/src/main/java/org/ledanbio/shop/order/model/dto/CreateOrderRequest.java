package org.ledanbio.shop.order.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
@Schema(name = "CreateOrderRequest", description = "Данные для оформления заказа")
public class CreateOrderRequest {
    @Schema(description = "Позиции заказа", minProperties = 1, requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "Корзина не может быть пустой")
    @Size(max = 100, message = "В заказе слишком много позиций")
    @Valid
    private List<OrderItemDto> items;

    @Schema(description = "Адрес доставки", example = "г. Москва, ул. Ленина, д. 1")
    @NotBlank(message = "Адрес доставки обязателен")
    @Size(max = 1000, message = "Адрес доставки слишком длинный")
    private String deliveryAddress;

    @Schema(description = "Телефон получателя", example = "+79991234567")
    @NotBlank(message = "Телефон доставки обязателен")
    @Pattern(regexp = "^[+0-9() .-]{7,30}$", message = "Некорректный номер телефона")
    private String deliveryPhone;

    @Schema(description = "Способ оплаты", example = "CARD")
    @NotBlank(message = "Способ оплаты обязателен")
    @Size(max = 50, message = "Способ оплаты слишком длинный")
    private String paymentMethod;

    @Schema(description = "Комментарий", example = "Позвонить перед доставкой")
    @Size(max = 1000, message = "Комментарий слишком длинный")
    private String comment;

    @Data
    @Schema(name = "CreateOrderItem", description = "Позиция заказа")
    public static class OrderItemDto {
        @Schema(description = "ID товара", example = "42", minimum = "1")
        @NotNull(message = "ID товара обязателен")
        @Positive(message = "ID товара должен быть положительным")
        private Long productId;

        @Schema(description = "Количество", example = "2", minimum = "1", maximum = "10000")
        @NotNull(message = "Количество обязательно")
        @Min(value = 1, message = "Количество должно быть >= 1")
        @Max(value = 10000, message = "Слишком большое количество")
        private Integer quantity;
    }
}