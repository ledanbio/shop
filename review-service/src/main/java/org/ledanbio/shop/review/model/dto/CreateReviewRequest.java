package org.ledanbio.shop.review.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

@Schema(name = "CreateReviewRequest", description = "Отзыв о купленном товаре; фотографии пока не загружаются")
public record CreateReviewRequest(
        @NotNull @Min(1) @Max(5) @Schema(example = "5") Integer rating,
        @Size(max = 150) @Schema(example = "Отличный товар") String title,
        @NotBlank @Size(max = 5000) @Schema(example = "Работает отлично, доставили быстро") String text,
        @NotNull @Positive @Schema(description = "ID завершённого заказа", example = "1001") Long orderId
) {}