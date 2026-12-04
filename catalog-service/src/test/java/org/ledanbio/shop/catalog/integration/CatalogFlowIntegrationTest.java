package org.ledanbio.shop.catalog.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class CatalogFlowIntegrationTest extends AbstractIntegrationTest {

    @Test
    void categoryAndProductAdminAndPublicFlow() {
        // 1. Create Category via Gateway headers
        Map<String, Object> categoryReq = Map.of(
                "name", "Test Category",
                "description", "Category Description",
                "attributeSchema", Map.of("fields", Map.of("color", Map.of("type", "string", "required", true)))
        );

        ResponseEntity<Map> catResp = rest.exchange(
                "/api/v1/admin/categories",
                HttpMethod.POST,
                new HttpEntity<>(categoryReq, gatewayAdminHeaders(1L, "admin@test.dev")),
                Map.class
        );

        assertEquals(HttpStatus.CREATED, catResp.getStatusCode());
        assertNotNull(catResp.getBody());
        Number catIdNum = (Number) catResp.getBody().get("id");
        Long categoryId = catIdNum.longValue();

        // 2. Public categories list
        ResponseEntity<Object[]> publicCats = rest.getForEntity("/api/v1/categories", Object[].class);
        assertEquals(HttpStatus.OK, publicCats.getStatusCode());

        // 3. Create Product in this category
        Map<String, Object> productReq = Map.of(
                "name", "Super Laptop",
                "sku", "LAP-001",
                "slug", "super-laptop",
                "brand", "TechCorp",
                "price", new BigDecimal("1299.99"),
                "stockQuantity", 10,
                "categoryId", categoryId,
                "attributes", Map.of("color", "silver")
        );

        ResponseEntity<Map> prodResp = rest.exchange(
                "/api/v1/admin/products",
                HttpMethod.POST,
                new HttpEntity<>(productReq, gatewayAdminHeaders(1L, "admin@test.dev")),
                Map.class
        );

        assertEquals(HttpStatus.CREATED, prodResp.getStatusCode(), String.valueOf(prodResp.getBody()));
        assertNotNull(prodResp.getBody());
        Number prodIdNum = (Number) prodResp.getBody().get("id");
        Long productId = prodIdNum.longValue();

        // 4. Public get product by ID
        ResponseEntity<Map> getProd = rest.getForEntity("/api/v1/products/" + productId, Map.class);
        assertEquals(HttpStatus.OK, getProd.getStatusCode());
        assertEquals("Super Laptop", getProd.getBody().get("name"));

        // 5. Public filters
        ResponseEntity<Map> filtersResp = rest.getForEntity("/api/v1/products/filters?categoryId=" + categoryId, Map.class);
        assertEquals(HttpStatus.OK, filtersResp.getStatusCode());
    }
}
