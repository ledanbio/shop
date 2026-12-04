package org.ledanbio.shop.review.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.review.model.dto.CreateReviewRequest;
import org.ledanbio.shop.review.model.dto.ReviewResponse;
import org.ledanbio.shop.review.security.AuthenticatedUser;
import org.ledanbio.shop.review.service.ReviewService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/products/{productId}/reviews")
@RequiredArgsConstructor
@Tag(name = "Reviews", description = "Отзывы о товарах")
public class ReviewController {

    private final ReviewService reviewService;

    @GetMapping
    @Operation(summary = "Получить опубликованные отзывы")
    @ApiResponse(responseCode = "200", description = "Отзывы успешно возвращены")
    public Page<ReviewResponse> get(@PathVariable Long productId, Pageable pageable) {
        return reviewService.getApproved(productId, pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Оставить отзыв после доставки заказа")
    @ApiResponse(responseCode = "201", description = "Отзыв создан и отправлен на модерацию")
    public ReviewResponse create(@PathVariable Long productId, @AuthenticationPrincipal AuthenticatedUser user,
                                 @Valid @RequestBody CreateReviewRequest request) {
        return reviewService.create(productId, user, request);
    }
}