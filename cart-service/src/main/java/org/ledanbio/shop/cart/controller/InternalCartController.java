package org.ledanbio.shop.cart.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.cart.service.CartService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Internal inter-service API (plan step 6). Reachable only from other services
 * inside the docker network; {@code /internal/**} is permitted at the service
 * security layer and must never be exposed through the api-gateway.
 */
@RestController
@RequestMapping("/internal/cart")
@RequiredArgsConstructor
@Tag(name = "Internal Cart API", description = "Внутренний межсервисный API для корзины")
public class InternalCartController {

    private final CartService cartService;

    @DeleteMapping("/{userId}")
    @Operation(summary = "Очистить корзину пользователя (внутренний API)")
    public ResponseEntity<Void> clearCart(@PathVariable Long userId) {
        cartService.clearCart(userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{userId}")
    @Operation(summary = "Получить снапшот корзины (внутренний API)")
    public ResponseEntity<Map<String, Integer>> snapshot(@PathVariable Long userId) {
        return ResponseEntity.ok(cartService.snapshot(userId));
    }
}