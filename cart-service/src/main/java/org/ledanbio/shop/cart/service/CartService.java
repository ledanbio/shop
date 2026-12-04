package org.ledanbio.shop.cart.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.cart.client.CatalogClient;
import org.ledanbio.shop.cart.client.ProductInfo;
import org.ledanbio.shop.cart.model.dto.CartItemRequest;
import org.ledanbio.shop.cart.model.dto.CartResponse;
import org.ledanbio.shop.cart.model.exception.InsufficientStockException;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartService {

    private final RedisTemplate<String, Integer> cartRedisTemplate;
    private final CatalogClient catalogClient;

    private static final String CART_KEY_PREFIX = "cart:";
    private static final long CART_TTL_DAYS = 30;

    private HashOperations<String, String, Integer> getHashOps() {
        return cartRedisTemplate.opsForHash();
    }

    private String getCartKey(Long userId) {
        return CART_KEY_PREFIX + userId;
    }

    public void addToCart(Long userId, CartItemRequest request) {
        String cartKey = getCartKey(userId);
        String productIdStr = request.getProductId().toString();

        ProductInfo product = requireActive(request.getProductId());
        validateStock(product, request.getQuantity());

        getHashOps().put(cartKey, productIdStr, request.getQuantity());
        cartRedisTemplate.expire(cartKey, CART_TTL_DAYS, TimeUnit.DAYS);
    }

    public void updateCartItem(Long userId, Long productId, Integer quantity) {
        ProductInfo product = requireActive(productId);
        validateStock(product, quantity);

        String cartKey = getCartKey(userId);
        getHashOps().put(cartKey, productId.toString(), quantity);
        cartRedisTemplate.expire(cartKey, CART_TTL_DAYS, TimeUnit.DAYS);
    }

    public CartResponse getCart(Long userId) {
        String cartKey = getCartKey(userId);

        Map<String, Integer> entries = getHashOps().entries(cartKey);
        if (entries.isEmpty()) {
            return CartResponse.empty();
        }

        // Batch-load all products from catalog in a single internal request (plan step 6).
        List<Long> productIds = entries.keySet().stream().map(Long::valueOf).toList();
        Map<Long, ProductInfo> products = catalogClient.findByIds(productIds);

        List<CartResponse.CartItemDto> items = entries.entrySet().stream()
                .map(entry -> {
                    Long productId = Long.parseLong(entry.getKey());
                    Integer quantity = entry.getValue();

                    ProductInfo product = products.get(productId);
                    if (product == null || quantity == null || quantity < 1) {
                        getHashOps().delete(cartKey, entry.getKey());
                        return null;
                    }

                    if (quantity > product.stockQuantity()) {
                        quantity = product.stockQuantity();
                        if (quantity == 0) {
                            getHashOps().delete(cartKey, entry.getKey());
                            return null;
                        }
                        getHashOps().put(cartKey, entry.getKey(), quantity);
                    }

                    BigDecimal subtotal = product.price()
                            .multiply(BigDecimal.valueOf(quantity));

                    return new CartResponse.CartItemDto(
                            product.id(),
                            product.name(),
                            product.imageUrl(),
                            product.price(),
                            quantity,
                            subtotal
                    );
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        int totalItems = items.stream()
                .mapToInt(CartResponse.CartItemDto::quantity)
                .sum();

        BigDecimal totalAmount = items.stream()
                .map(CartResponse.CartItemDto::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new CartResponse(items, totalItems, totalAmount);
    }

    public void removeFromCart(Long userId, Long productId) {
        getHashOps().delete(getCartKey(userId), productId.toString());
    }

    public void clearCart(Long userId) {
        cartRedisTemplate.delete(getCartKey(userId));
    }

    public boolean isEmpty(Long userId) {
        Map<String, Integer> entries = getHashOps().entries(getCartKey(userId));
        return entries == null || entries.isEmpty();
    }

    /** Snapshot used by order-service (plan step 6): id -> quantity at checkout time. */
    public Map<String, Integer> snapshot(Long userId) {
        Map<String, Integer> entries = getHashOps().entries(getCartKey(userId));
        return entries == null ? Collections.emptyMap() : entries;
    }

    private ProductInfo requireActive(Long productId) {
        return catalogClient.findById(productId)
                .orElseThrow(() -> new org.ledanbio.shop.cart.model.exception.ResourceNotFoundException(
                        "Товар с ID " + productId + " не найден или удален"));
    }

    private void validateStock(ProductInfo product, Integer quantity) {
        if (quantity == null || quantity < 1) {
            throw new IllegalArgumentException("Количество должно быть не менее 1");
        }
        if (product.stockQuantity() == null || quantity > product.stockQuantity()) {
            throw new InsufficientStockException(
                    "Недостаточно товара: " + product.name() +
                            ". Доступно: " + product.stockQuantity());
        }
    }
}