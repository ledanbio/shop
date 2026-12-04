package org.ledanbio.shop.order.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.ledanbio.shop.order.security.InternalServiceTokenProvider;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Client for the cart-service internal API (plan step 7). After the saga
 * confirms stock for an order, order-service clears the user's cart through
 * {@code DELETE /internal/cart/{userId}}. Clearing is best-effort: the order
 * is already confirmed, and cart-service might be briefly unavailable.
 */
@Slf4j
@Component
public class CartClient {

    private final RestClient restClient;

    public CartClient(@Value("${app.cart-service.url:http://localhost:8085}") String cartServiceUrl,
                      InternalServiceTokenProvider tokenProvider, RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.clone()
                .baseUrl(cartServiceUrl)
                .requestInterceptor((request, body, execution) -> {
                    request.getHeaders().set("X-Internal-Token", tokenProvider.issue("cart-service"));
                    return execution.execute(request, body);
                })
                .build();
    }

    public void clearCart(Long userId) {
        try {
            restClient.delete()
                    .uri("/internal/cart/{userId}", userId)
                    .retrieve()
                    .toBodilessEntity();
            log.debug("Cart cleared for user {}", userId);
        } catch (Exception e) {
            log.warn("Не удалось очистить корзину пользователя {} в cart-service: {}", userId, e.getMessage());
        }
    }
}
