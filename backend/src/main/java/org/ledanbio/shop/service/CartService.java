package org.ledanbio.shop.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.handler.exception.ResourceNotFoundException;
import org.ledanbio.shop.handler.exception.InsufficientStockException;
import org.ledanbio.shop.model.dto.CartItemRequest;
import org.ledanbio.shop.model.dto.CartResponse;
import org.ledanbio.shop.model.entity.Product;
import org.ledanbio.shop.repository.ProductRepository;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartService {

    // ✅ Инжектим типизированный шаблон
    private final RedisTemplate<String, Integer> cartRedisTemplate;
    private final ProductRepository productRepository;

    private static final String CART_KEY_PREFIX = "cart:";
    private static final long CART_TTL_DAYS = 30;

    // ✅ Теперь возвращает правильный тип
    private HashOperations<String, String, Integer> getHashOps() {
        return cartRedisTemplate.opsForHash();
    }

    private String getCartKey(Long userId) {
        return CART_KEY_PREFIX + userId;
    }

    public void addToCart(Long userId, CartItemRequest request) {
        String cartKey = getCartKey(userId);
        String productIdStr = request.getProductId().toString();

        Product product = productRepository.findActiveById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Товар не найден"));

        validateStock(product, request.getQuantity());

        getHashOps().put(cartKey, productIdStr, request.getQuantity());
        cartRedisTemplate.expire(cartKey, CART_TTL_DAYS, TimeUnit.DAYS);
    }

    public void updateCartItem(Long userId, Long productId, Integer quantity) {
        Product product = productRepository.findActiveById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Товар не найден"));
        validateStock(product, quantity);

        String cartKey = getCartKey(userId);
        getHashOps().put(cartKey, productId.toString(), quantity);
        cartRedisTemplate.expire(cartKey, CART_TTL_DAYS, TimeUnit.DAYS);
    }

    @Transactional(readOnly = true)
    public CartResponse getCart(Long userId) {
        String cartKey = getCartKey(userId);

        // ✅ Теперь entries() возвращает Map<String, Integer>
        Map<String, Integer> entries = getHashOps().entries(cartKey);

        if (entries.isEmpty()) {
            return CartResponse.empty();
        }

        List<CartResponse.CartItemDto> items = entries.entrySet().stream()
                .map(entry -> {
                    Long productId = Long.parseLong(entry.getKey());
                    Integer quantity = entry.getValue();

                    Product product = productRepository.findActiveById(productId).orElse(null);
                    if (product == null || quantity == null || quantity < 1) {
                        getHashOps().delete(cartKey, entry.getKey());
                        return null;
                    }

                    if (quantity > product.getStockQuantity()) {
                        quantity = product.getStockQuantity();
                        if (quantity == 0) {
                            getHashOps().delete(cartKey, entry.getKey());
                            return null;
                        }
                        getHashOps().put(cartKey, entry.getKey(), quantity);
                    }

                    BigDecimal subtotal = product.getPrice()
                            .multiply(BigDecimal.valueOf(quantity));

                    return new CartResponse.CartItemDto(
                            product.getId(),
                            product.getName(),
                            product.getImageUrl(),
                            product.getPrice(),
                            quantity,
                            subtotal
                    );
                })
                .filter(java.util.Objects::nonNull)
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

    private void validateStock(Product product, Integer quantity) {
        if (quantity == null || quantity < 1) {
            throw new IllegalArgumentException("Количество должно быть не менее 1");
        }
        if (product.getStockQuantity() == null || quantity > product.getStockQuantity()) {
            throw new InsufficientStockException(
                    "Недостаточно товара: " + product.getName() +
                            ". Доступно: " + product.getStockQuantity());
        }
    }
}
