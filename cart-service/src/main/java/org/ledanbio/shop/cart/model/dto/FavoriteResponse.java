package org.ledanbio.shop.cart.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(name = "FavoriteResponse", description = "Товар в избранном")
public record FavoriteResponse(
        Long productId,
        String name,
        BigDecimal price,
        String imageUrl,
        String categoryName
) {}