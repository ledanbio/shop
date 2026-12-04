package org.ledanbio.shop.cart.integration;

import org.junit.jupiter.api.Test;
import org.ledanbio.shop.cart.client.CatalogClient;
import org.ledanbio.shop.cart.client.ProductInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

/**
 * Cart flow over the real HTTP API with Postgres + Redis from Testcontainers.
 * The CatalogClient is mocked because catalog-service runs as a separate process;
 * the room for N+1 is exercised at the unit level.
 */
class CartFlowIntegrationTest extends AbstractIntegrationTest {

    @MockitoBean
    private CatalogClient catalogClient;

    @Autowired
    private org.springframework.data.redis.core.RedisTemplate<String, Integer> cartRedisTemplate;

    private static final Long PRODUCT_ID = 42L;

    private ProductInfo productInfo(int stock) {
        return new ProductInfo(PRODUCT_ID, "Ноутбук", new BigDecimal("999.99"), stock,
                "/uploads/products/laptop.jpg", "Электроника", true);
    }

    @Test
    void addGetUpdateAndRemoveCartItem() {
        when(catalogClient.findByIds(anyCollection())).thenReturn(Map.of(PRODUCT_ID, productInfo(10)));
        when(catalogClient.findById(PRODUCT_ID)).thenReturn(java.util.Optional.of(productInfo(10)));

        String token = generateToken(7L, "cart1@test.dev", "ROLE_USER");

        // add
        ResponseEntity<Void> added = rest.exchange("/api/v1/cart/items", HttpMethod.POST,
                new HttpEntity<>(Map.of("productId", PRODUCT_ID, "quantity", 2), jsonHeaders(token)), Void.class);
        assertEquals(HttpStatus.OK, added.getStatusCode());

        // get
        ResponseEntity<Map> cart = rest.exchange("/api/v1/cart", HttpMethod.GET,
                new HttpEntity<>(jsonHeaders(token)), Map.class);
        assertEquals(HttpStatus.OK, cart.getStatusCode());
        assertEquals(2, ((Number) cart.getBody().get("totalItems")).intValue());
        assertEquals(0, new BigDecimal(cart.getBody().get("totalAmount").toString())
                .compareTo(new BigDecimal("1999.98")));
        List<?> items = (List<?>) cart.getBody().get("items");
        assertEquals(1, items.size());
        Map<?, ?> item = (Map<?, ?>) items.get(0);
        assertEquals(PRODUCT_ID, ((Number) item.get("productId")).longValue());

        // update
        ResponseEntity<Void> updated = rest.exchange("/api/v1/cart/items/" + PRODUCT_ID, HttpMethod.PUT,
                new HttpEntity<>(Map.of("productId", PRODUCT_ID, "quantity", 3), jsonHeaders(token)), Void.class);
        assertEquals(HttpStatus.NO_CONTENT, updated.getStatusCode());
        cart = rest.exchange("/api/v1/cart", HttpMethod.GET, new HttpEntity<>(jsonHeaders(token)), Map.class);
        assertEquals(3, ((Number) cart.getBody().get("totalItems")).intValue());

        // remove
        rest.exchange("/api/v1/cart/items/" + PRODUCT_ID, HttpMethod.DELETE,
                new HttpEntity<>(jsonHeaders(token)), Void.class);
        cart = rest.exchange("/api/v1/cart", HttpMethod.GET, new HttpEntity<>(jsonHeaders(token)), Map.class);
        assertEquals(0, ((Number) cart.getBody().get("totalItems")).intValue());
        assertTrue(((List<?>) cart.getBody().get("items")).isEmpty());
    }

    @Test
    void gatewayTrustedIdentityHeadersWorkForCart() {
        when(catalogClient.findById(PRODUCT_ID)).thenReturn(java.util.Optional.of(productInfo(5)));
        when(catalogClient.findByIds(any())).thenReturn(Map.of(PRODUCT_ID, productInfo(5)));

        HttpHeaders headers = gatewayUserHeaders(7L, "gw@test.ru");
        ResponseEntity<Void> added = rest.exchange("/api/v1/cart/items", HttpMethod.POST,
                new HttpEntity<>(Map.of("productId", PRODUCT_ID, "quantity", 1), headers), Void.class);
        assertEquals(HttpStatus.OK, added.getStatusCode());

        ResponseEntity<Map> cart = rest.exchange("/api/v1/cart", HttpMethod.GET,
                new HttpEntity<>(headers), Map.class);
        assertEquals(HttpStatus.OK, cart.getStatusCode());
        assertEquals(1, ((Number) cart.getBody().get("totalItems")).intValue());
    }

    @Test
    void clearCartEmptiesEverything() {
        when(catalogClient.findById(PRODUCT_ID)).thenReturn(java.util.Optional.of(productInfo(3)));
        when(catalogClient.findByIds(any())).thenReturn(Map.of(PRODUCT_ID, productInfo(3)));

        String token = generateToken(333L, "user3@test.ru", "ROLE_USER");
        rest.exchange("/api/v1/cart/items", HttpMethod.POST,
                new HttpEntity<>(Map.of("productId", PRODUCT_ID, "quantity", 1), jsonHeaders(token)), Void.class);
        rest.exchange("/api/v1/cart", HttpMethod.DELETE, new HttpEntity<>(jsonHeaders(token)), Void.class);

        ResponseEntity<Map> cart = rest.exchange("/api/v1/cart", HttpMethod.GET,
                new HttpEntity<>(jsonHeaders(token)), Map.class);
        assertEquals(0, ((Number) cart.getBody().get("totalItems")).intValue());
    }
}