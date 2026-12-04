package org.ledanbio.shop.review.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.review.model.dto.ReviewResponse;
import org.ledanbio.shop.review.model.dto.UpdateReviewStatusRequest;
import org.ledanbio.shop.review.service.ReviewService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/reviews")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin reviews", description = "Модерация отзывов")
public class AdminReviewController {

    private final ReviewService reviewService;

    //TODO: получение всех отзывов

    @PatchMapping("/{id}/status")
    @Operation(summary = "Изменить статус отзыва")
    @ApiResponse(responseCode = "200", description = "Статус отзыва изменён")
    public ResponseEntity<ReviewResponse> updateStatus(@PathVariable Long id,
                                                       @Valid @RequestBody UpdateReviewStatusRequest request) {
        return ResponseEntity.ok(reviewService.updateStatus(id, request.status()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить отзыв")
    @ApiResponse(responseCode = "204", description = "Отзыв удалён")
    public void delete(@PathVariable Long id) {
        reviewService.delete(id);
    }
}