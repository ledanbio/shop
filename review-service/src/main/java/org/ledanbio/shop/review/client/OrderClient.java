package org.ledanbio.shop.review.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.ledanbio.shop.review.security.InternalServiceTokenProvider;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Client for the order-service internal API (plan step 8). The review domain
 * never queries order tables directly; it verifies "bought and delivered"
 * through {@code GET /internal/orders/delivered} in order-service.
 */
@Slf4j
@Component
public class OrderClient {

    private final RestClient restClient;

    public OrderClient(@Value("${app.order-service.url:http://localhost:8086}") String orderServiceUrl,
                       InternalServiceTokenProvider tokenProvider, RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.clone()
                .baseUrl(orderServiceUrl)
                .requestInterceptor((request, body, execution) -> {
                    request.getHeaders().set("X-Internal-Token", tokenProvider.issue("order-service"));
                    return execution.execute(request, body);
                })
                .build();
    }

    public boolean hasDeliveredProduct(Long userId, Long productId, Long orderId) {
        try {
            Boolean result = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/internal/orders/delivered")
                            .queryParam("userId", userId)
                            .queryParam("productId", productId)
                            .queryParam("orderId", orderId)
                            .build())
                    .retrieve()
                    .body(Boolean.class);
            return Boolean.TRUE.equals(result);
        } catch (Exception e) {
            log.warn("Order-service delivered lookup failed (orderId={}): {}", orderId, e.getMessage());
            return false;
        }
    }
}
