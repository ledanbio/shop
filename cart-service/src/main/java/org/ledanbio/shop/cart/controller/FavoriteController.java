package org.ledanbio.shop.cart.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.cart.model.dto.FavoriteResponse;
import org.ledanbio.shop.cart.security.AuthenticatedUser;
import org.ledanbio.shop.cart.service.FavoriteService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/favorites")
@RequiredArgsConstructor
@Tag(name = "Favorites", description = "Избранные товары пользователя")
public class FavoriteController {
    private final FavoriteService favoriteService;

    @GetMapping
    @Operation(summary = "Получить избранное")
    @ApiResponse(responseCode = "200", description = "Страница избранных товаров успешно возвращена")
    public Page<FavoriteResponse> get(@AuthenticationPrincipal AuthenticatedUser user, Pageable pageable) {
        return favoriteService.getFavorites(user.id(), pageable);
    }

    @PostMapping("/{productId}")
    @Operation(summary = "Добавить товар в избранное")
    @ApiResponse(responseCode = "204", description = "Товар добавлен в избранное")
    public ResponseEntity<Void> add(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long productId) {
        favoriteService.add(user.id(), productId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{productId}")
    @Operation(summary = "Удалить товар из избранного")
    @ApiResponse(responseCode = "204", description = "Товар удалён из избранного")
    public ResponseEntity<Void> remove(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long productId) {
        favoriteService.remove(user.id(), productId);
        return ResponseEntity.noContent().build();
    }
}