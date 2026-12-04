package org.ledanbio.shop.cart.client;

import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.cart.security.InternalServiceTokenProvider;
import org.ledanbio.shop.cart.model.exception.CatalogUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Synchronous client for the catalog-service internal products API.
 *
 * <p>Supports batch lookup ({@code GET /internal/products?ids=1,2,3}) to avoid
 * N+1 when rendering the cart or a favorites page (plan step 6 risk
 * "N+1 cart to catalog" — mitigated by batch GET).</p>
 */
@Slf4j
@Component
public class CatalogClient {

    private static final ParameterizedTypeReference<List<ProductInfo>> PRODUCT_LIST_TYPE =
            new ParameterizedTypeReference<>() {};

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
     * Batch loads active products by id. Unknown / deleted / inactive ids are simply
     * absent from the returned map (matching the old monolith {@code findActive}
     * semantics used by cart and favorites).
     */
    public Map<Long, ProductInfo> findByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            List<ProductInfo> products = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/internal/products")
                            .queryParam("ids", joinIds(ids))
                            .build())
                    .retrieve()
                    .body(PRODUCT_LIST_TYPE);
            if (products == null) {
                return Collections.emptyMap();
            }
            return products.stream()
                    .filter(p -> p != null && p.id() != null)
                    .collect(Collectors.toMap(ProductInfo::id, Function.identity()));
        } catch (HttpClientErrorException e) {
            log.warn("Catalog batch lookup failed with status {}: {}", e.getStatusCode(), e.getResponseBodyAsString());
            if (e.getStatusCode().value() == 404) {
                return Collections.emptyMap();
            }
            throw new CatalogUnavailableException(e);
        } catch (Exception e) {
            log.warn("Catalog batch lookup failed: {}", e.getMessage());
            throw new CatalogUnavailableException(e);
        }
    }

    /**
     * Resolves a single product, or empty when it is not found/inactive.
     * Uses the same batch endpoint to keep the catalog interface minimal.
     */
    public Optional<ProductInfo> findById(Long id) {
        return Optional.ofNullable(findByIds(List.of(id)).get(id));
    }

    private String joinIds(Collection<Long> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }
}
