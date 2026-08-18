package org.ledanbio.shop.model.dto;

import jakarta.validation.constraints.NotNull;
import org.ledanbio.shop.model.enums.ReviewStatus;

public record UpdateReviewStatusRequest(@NotNull ReviewStatus status) {}
