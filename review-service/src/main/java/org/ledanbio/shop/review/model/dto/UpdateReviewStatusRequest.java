package org.ledanbio.shop.review.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import org.ledanbio.shop.review.model.enums.ReviewStatus;

@Schema(name = "UpdateReviewStatusRequest", description = "Новый статус модерации отзыва")
public record UpdateReviewStatusRequest(@NotNull ReviewStatus status) {}