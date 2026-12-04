package org.ledanbio.shop.order.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.ledanbio.shop.order.security.InternalServiceTokenProvider;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;

/**
 * Synchronous client for the catalog-service internal products API (plan step 7).
 * Used during checkout to fetch product snapshots (name, price, image) before
 * the {@code OrderStockReserveRequested} event is published.
 */
@Slf4j
@Component
public class CatalogClient {

    public record ProductInfo(
            Long id,
            String name,
            BigDecimal price,
            Integer stockQuantity,
            String imageUrl,
            String categoryName,
            Boolean isActive
    ) {}

    private final RestClient restClient;

    public CatalogClient(@Value("${app.catalog-service.url:http://localhost:8084}") String catalogServiceUrl,
                         InternalServiceTokenProvider tokenProvider, RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.clone()
                .baseUrl(catalogServiceUrl)
                .requestInterceptor((request, body, execution) -> {
                    request.getHeaders().set("X-Internal-Token", tokenProvider.issue("catalog-service"));
                    return execution.execute(request, body);
                })
                .build();
    }

    public ProductInfo findById(Long productId) {
        List<ProductInfo> products = findByIds(List.of(productId));
        return products.isEmpty() ? null : products.getFirst();
    }

    public List<ProductInfo> findByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        try {
            return restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/internal/products")
                            .queryParam("ids", ids.stream().map(String::valueOf)
                                    .collect(java.util.stream.Collectors.joining(",")))
                            .build())
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
        } catch (HttpClientErrorException e) {
            log.warn("Catalog lookup failed with status {}: {}", e.getStatusCode(), e.getResponseBodyAsString());
            return List.of();
        } catch (Exception e) {
            log.warn("Catalog lookup failed: {}", e.getMessage());
            return List.of();
        }
    }
}
