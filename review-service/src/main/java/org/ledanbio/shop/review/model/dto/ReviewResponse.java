package org.ledanbio.shop.review.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.ledanbio.shop.review.model.enums.ReviewStatus;

import java.time.LocalDateTime;
import java.util.List;

@Schema(name = "ReviewResponse", description = "Отзыв о товаре")
public record ReviewResponse(Long id, Long productId, Long userId, String authorName,
                             Integer rating, String title, String text, ReviewStatus status,
                             List<String> imageUrls, LocalDateTime createdAt) {}