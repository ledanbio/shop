package org.ledanbio.shop.cart.controller;

import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.cart.model.dto.CartItemRequest;
import org.ledanbio.shop.cart.model.dto.CartResponse;
import org.ledanbio.shop.cart.security.AuthenticatedUser;
import org.ledanbio.shop.cart.service.CartService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cart")
@RequiredArgsConstructor
@Tag(name = "Cart", description = "Корзина авторизованного пользователя")
public class CartController {

    private final CartService cartService;

    @PostMapping("/items")
    @Operation(summary = "Добавить товар в корзину")
    @ApiResponse(responseCode = "200", description = "Товар добавлен в корзину")
    public ResponseEntity<Void> addToCart(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody CartItemRequest request) {

        cartService.addToCart(currentUser.id(), request);
        return ResponseEntity.ok().build();
    }


    @GetMapping
    @Operation(summary = "Получить актуальную корзину")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Корзина успешно возвращена"),
            @ApiResponse(responseCode = "401", description = "Требуется авторизация")})
    public ResponseEntity<CartResponse> getCart(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        CartResponse cart = cartService.getCart(currentUser.id());
        return ResponseEntity.ok(cart);
    }

    @PutMapping("/items/{productId}")
    @Operation(summary = "Изменить количество товара")
    @ApiResponse(responseCode = "204", description = "Количество изменено")
    public ResponseEntity<Void> updateCartItem(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long productId,
            @Valid @RequestBody CartItemRequest request) {
        if (!productId.equals(request.getProductId())) {
            throw new IllegalArgumentException("ID товара в URL и теле запроса должны совпадать");
        }
        cartService.updateCartItem(currentUser.id(), productId, request.getQuantity());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/items/{productId}")
    @Operation(summary = "Удалить товар из корзины")
    @ApiResponse(responseCode = "204", description = "Товар удалён")
    public ResponseEntity<Void> removeFromCart(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long productId) {

        cartService.removeFromCart(currentUser.id(), productId);
        return ResponseEntity.noContent().build();
    }


    @DeleteMapping
    @Operation(summary = "Очистить корзину")
    @ApiResponse(responseCode = "204", description = "Корзина очищена")
    public ResponseEntity<Void> clearCart(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        cartService.clearCart(currentUser.id());
        return ResponseEntity.noContent().build();
    }
}