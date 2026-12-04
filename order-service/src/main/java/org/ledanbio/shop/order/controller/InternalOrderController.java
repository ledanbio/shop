package org.ledanbio.shop.order.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.order.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Internal inter-service API (plan step 7). reachable only from other services
 * inside the docker network; {@code /internal/**} is permitted at the service
 * security layer and must never be exposed through the api-gateway.
 *
 * <p>review-service uses {@code GET /internal/orders/delivered} to verify a
 * user actually received a product before posting a review — the review domain
 * never queries order tables directly.</p>
 */
@RestController
@RequestMapping("/internal/orders")
@RequiredArgsConstructor
@Tag(name = "Internal Orders API", description = "Внутренний межсервисный API для заказов")
public class InternalOrderController {

    private final OrderService orderService;

    @GetMapping("/delivered")
    @Operation(summary = "Проверить доставленный заказ с товаром (внутренний API)")
    public ResponseEntity<Boolean> hasDeliveredProduct(
            @RequestParam Long orderId,
            @RequestParam Long userId,
            @RequestParam Long productId) {
        return ResponseEntity.ok(orderService.hasDeliveredProduct(userId, productId, orderId));
    }
}