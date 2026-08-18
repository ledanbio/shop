package org.ledanbio.shop.service;

import org.ledanbio.shop.handler.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class ProductAttributeValidator {
    @SuppressWarnings("unchecked")
    public void validate(Map<String, Object> attributes, Map<String, Object> schema) {
        Map<String, Object> safeAttributes = attributes == null ? Map.of() : attributes;
        Map<String, Object> fields = schema == null ? Map.of() : asMap(schema.get("fields"));

        for (String key : safeAttributes.keySet()) {
            if (!fields.containsKey(key)) {
                throw new BadRequestException("Неизвестная характеристика категории: " + key);
            }
        }
        for (Map.Entry<String, Object> entry : fields.entrySet()) {
            Map<String, Object> definition = asMap(entry.getValue());
            Object value = safeAttributes.get(entry.getKey());
            if (Boolean.TRUE.equals(definition.get("required")) && value == null) {
                throw new BadRequestException("Обязательная характеристика отсутствует: " + entry.getKey());
            }
            if (value == null) continue;
            validateType(entry.getKey(), value, definition);
        }
    }

    private void validateType(String key, Object value, Map<String, Object> definition) {
        String type = String.valueOf(definition.getOrDefault("type", "string"));
        if ("integer".equals(type) && !(value instanceof Integer || value instanceof Long)) fail(key, "целым числом");
        if ("number".equals(type) && !(value instanceof Number)) fail(key, "числом");
        if ("string".equals(type) && !(value instanceof String)) fail(key, "строкой");
        if ("boolean".equals(type) && !(value instanceof Boolean)) fail(key, "boolean");

        if (value instanceof Number number) {
            double numeric = number.doubleValue();
            if (definition.get("min") instanceof Number min && numeric < min.doubleValue()) fail(key, "не меньше " + min);
            if (definition.get("max") instanceof Number max && numeric > max.doubleValue()) fail(key, "не больше " + max);
        }
        Object allowed = definition.get("allowed_values");
        if (allowed instanceof Collection<?> values && !values.contains(value)) {
            fail(key, "одним из допустимых значений: " + values);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        return value instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
    }

    private void fail(String key, String requirement) {
        throw new BadRequestException("Характеристика '" + key + "' должна быть " + requirement);
    }
}
