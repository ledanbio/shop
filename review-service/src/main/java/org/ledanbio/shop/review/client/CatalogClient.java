package org.ledanbio.shop.review.client;

import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.review.security.InternalServiceTokenProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Client for the catalog-service internal products API (plan step 8).
 *
 * <p>The review domain no longer reads the {@code shop_catalog.products} table
 * directly — it verifies the product is active through
 * {@code GET /internal/products/{id}} in catalog-service before accepting a
 * review.</p>
 */
@Slf4j
@Component
public class CatalogClient {

    private final RestClient restClient;

    public CatalogClient(@Value("${app.catalog-service.url:http://localhost:8084}") String catalogServiceUrl,
                         InternalServiceTokenProvider tokenProvider, RestClient.Builder restClientBuilder) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(3000);
        requestFactory.setReadTimeout(5000);
        this.restClient = restClientBuilder.clone()
                .baseUrl(catalogServiceUrl)
                .requestFactory(requestFactory)
                .requestInterceptor((request, body, execution) -> {
                    request.getHeaders().set("X-Internal-Token", tokenProvider.issue("catalog-service"));
                    return execution.execute(request, body);
                })
                .build();
    }

    /**
     * @return true when the product exists and is active (not deleted).
     */
    public boolean isActiveProduct(Long productId) {
        try {
            restClient.get()
                    .uri("/internal/products/{id}", productId)
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (HttpClientErrorException.NotFound e) {
            return false;
        } catch (Exception e) {
            log.warn("Catalog product lookup failed (productId={}): {}", productId, e.getMessage());
            return true; // optimistic: let the review through; catalog is source of truth for the rating event
        }
    }
}
