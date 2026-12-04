package org.ledanbio.shop.catalog.service;

import org.ledanbio.shop.catalog.model.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

@Component
public class ProductAttributeValidator {

    public void validate(Map<String, Object> attributes, Map<String, Object> schema) {
        Map<String, Object> safeAttributes = attributes == null ? Map.of() : attributes;
        Map<String, Object> fields = schema == null ? Map.of() : asMap(schema.get("fields"));

        // 1. Проверка на неизвестные характеристики
        for (String key : safeAttributes.keySet()) {
            if (!fields.containsKey(key)) {
                throw new BadRequestException("Неизвестная характеристика категории: " + key);
            }
        }

        // 2. Проверка обязательных и типа
        for (Map.Entry<String, Object> entry : fields.entrySet()) {
            Map<String, Object> definition = asMap(entry.getValue());
            Object value = safeAttributes.get(entry.getKey());

            if (Boolean.TRUE.equals(definition.get("required")) && value == null) {
                throw new BadRequestException("Обязательная характеристика отсутствует: " + entry.getKey());
            }

            if (value == null) continue;

            validateTypeAndConstraints(entry.getKey(), value, definition);
        }
    }

    private void validateTypeAndConstraints(String key, Object value, Map<String, Object> definition) {
        String type = String.valueOf(definition.getOrDefault("type", "string"));

        // 1. Проверка типов с поддержкой BigDecimal и явной ошибкой на неизвестный тип
        switch (type) {
            case "integer" -> {
                if (!(value instanceof Number n && isIntegral(n))) fail(key, "целым числом");
            }
            case "number" -> {
                if (!(value instanceof Number)) fail(key, "числом");
            }
            case "string", "enum" -> {
                if (!(value instanceof String)) fail(key, "строкой");
            }
            case "boolean" -> {
                if (!(value instanceof Boolean)) fail(key, "логическим значением (boolean)");
            }
            default -> throw new IllegalStateException("Неподдерживаемый тип характеристики в схеме: " + type);
        }

        // 2. Проверка диапазона min / max
        if (value instanceof Number number) {
            double numeric = number.doubleValue();
            if (definition.get("min") instanceof Number min && numeric < min.doubleValue()) {
                fail(key, "не меньше " + min);
            }
            if (definition.get("max") instanceof Number max && numeric > max.doubleValue()) {
                fail(key, "не больше " + max);
            }
        }

        // 3. Проверка перечисления allowed_values
        Object allowed = definition.get("allowed_values");
        if (allowed instanceof Collection<?> values) {
            boolean match = values.stream().anyMatch(val -> equalsIgnoreNumberType(val, value));
            if (!match) {
                fail(key, "одним из допустимых значений: " + values);
            }
        }
    }

    private boolean isIntegral(Number number) {
        if (number instanceof Integer || number instanceof Long || number instanceof Short || number instanceof Byte) {
            return true;
        }
        if (number instanceof BigDecimal bd) {
            return bd.stripTrailingZeros().scale() <= 0;
        }
        double d = number.doubleValue();
        return Double.isFinite(d) && d == Math.floor(d);
    }

    private boolean equalsIgnoreNumberType(Object a, Object b) {
        if (a instanceof Number n1 && b instanceof Number n2) {
            return Double.compare(n1.doubleValue(), n2.doubleValue()) == 0;
        }
        return Objects.equals(a, b);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        return value instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
    }

    private void fail(String key, String expected) {
        throw new BadRequestException("Значение характеристики '" + key + "' должно быть " + expected);
    }
}
