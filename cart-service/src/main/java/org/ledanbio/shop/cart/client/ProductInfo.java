package org.ledanbio.shop.cart.client;

import java.math.BigDecimal;

/**
 * Denormalized product projection received from catalog-service internal API
 * ({@code GET /internal/products?ids=}). cart-service owns neither the product
 * rows nor the catalog DB schema, so enrichment happens over HTTP (plan step 6).
 */
public record ProductInfo(
        Long id,
        String name,
        BigDecimal price,
        Integer stockQuantity,
        String imageUrl,
        String categoryName,
        Boolean isActive
) {}