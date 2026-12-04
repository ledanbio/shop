package org.ledanbio.shop.catalog.integration;

import org.junit.jupiter.api.Test;
import org.ledanbio.shop.catalog.model.dto.StockOperationResponse;
import org.ledanbio.shop.catalog.model.dto.StockReleaseRequest;
import org.ledanbio.shop.catalog.model.dto.StockReserveRequest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class StockInternalApiIntegrationTest extends AbstractIntegrationTest {

    @Test
    void internalStockReserveAndReleaseFlow() {
        // 1. Create Category & Product
        ResponseEntity<Map> catResp = rest.exchange(
                "/api/v1/admin/categories",
                HttpMethod.POST,
                new HttpEntity<>(Map.of("name", "Stock Test Category"), gatewayAdminHeaders(1L, "admin@test.dev")),
                Map.class
        );
        Long categoryId = ((Number) catResp.getBody().get("id")).longValue();

        Map<String, Object> productReq = Map.of(
                "name", "Stock Item",
                "sku", "STK-001",
                "slug", "stock-item",
                "price", new BigDecimal("100.00"),
                "stockQuantity", 5,
                "categoryId", categoryId
        );

        ResponseEntity<Map> prodResp = rest.exchange(
                "/api/v1/admin/products",
                HttpMethod.POST,
                new HttpEntity<>(productReq, gatewayAdminHeaders(1L, "admin@test.dev")),
                Map.class
        );
        Long productId = ((Number) prodResp.getBody().get("id")).longValue();

        // 2. Internal GET product by ID
        ResponseEntity<Map> internalGet = rest.exchange(
                "/internal/products/" + productId, HttpMethod.GET,
                new HttpEntity<>(internalHeaders()), Map.class);
        assertEquals(HttpStatus.OK, internalGet.getStatusCode(), String.valueOf(internalGet.getBody()));
        assertEquals(5, ((Number) internalGet.getBody().get("stockQuantity")).intValue());

        // 3. Reserve stock (3 units)
        StockReserveRequest reserveReq = new StockReserveRequest(productId, 3);
        ResponseEntity<StockOperationResponse> reserveResp = rest.exchange(
                "/internal/products/reserve-stock",
                HttpMethod.POST,
                new HttpEntity<>(reserveReq, internalHeaders()),
                StockOperationResponse.class
        );
        assertEquals(HttpStatus.OK, reserveResp.getStatusCode());
        assertNotNull(reserveResp.getBody());
        assertTrue(reserveResp.getBody().success());
        assertEquals(2, reserveResp.getBody().remainingStock());

        // 4. Reserve stock exceeding remaining (fails with 409 Conflict)
        StockReserveRequest overReserveReq = new StockReserveRequest(productId, 5);
        ResponseEntity<Map> overReserveResp = rest.exchange(
                "/internal/products/reserve-stock",
                HttpMethod.POST,
                new HttpEntity<>(overReserveReq, internalHeaders()),
                Map.class
        );
        assertEquals(HttpStatus.CONFLICT, overReserveResp.getStatusCode());

        // 5. Release stock (2 units)
        StockReleaseRequest releaseReq = new StockReleaseRequest(productId, 2);
        ResponseEntity<StockOperationResponse> releaseResp = rest.exchange(
                "/internal/products/release-stock",
                HttpMethod.POST,
                new HttpEntity<>(releaseReq, internalHeaders()),
                StockOperationResponse.class
        );
        assertEquals(HttpStatus.OK, releaseResp.getStatusCode());
        assertEquals(4, releaseResp.getBody().remainingStock());
    }
}
