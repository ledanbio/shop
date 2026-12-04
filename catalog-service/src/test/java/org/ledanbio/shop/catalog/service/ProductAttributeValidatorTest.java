package org.ledanbio.shop.catalog.service;

import org.junit.jupiter.api.Test;
import org.ledanbio.shop.catalog.model.exception.BadRequestException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProductAttributeValidatorTest {
    private final ProductAttributeValidator validator = new ProductAttributeValidator();

    private Map<String, Object> mouseSchema() {
        return Map.of("fields", Map.of(
                "dpi", Map.of("type", "integer", "required", true, "min", 100, "max", 50000),
                "connection", Map.of("type", "enum", "allowed_values", java.util.List.of("WIRED", "WIRELESS"))));
    }

    @Test
    void acceptsValidCategoryAttributes() {
        assertDoesNotThrow(() -> validator.validate(
                Map.of("dpi", 16000, "connection", "WIRELESS"), mouseSchema()));
    }

    @Test
    void rejectsUnknownAttribute() {
        assertThrows(BadRequestException.class,
                () -> validator.validate(Map.of("rgb", true), mouseSchema()));
    }

    @Test
    void rejectsInvalidRange() {
        assertThrows(BadRequestException.class,
                () -> validator.validate(Map.of("dpi", 50), mouseSchema()));
    }
}
