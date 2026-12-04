package org.ledanbio.shop.catalog.repository.specification;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.ledanbio.shop.catalog.model.entity.Category;
import org.ledanbio.shop.catalog.model.entity.Product;
import org.ledanbio.shop.catalog.service.SearchNormalizer;
import org.springframework.data.jpa.domain.Specification;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.Map;

public class ProductSpecification {


    private static final ObjectMapper ATTRIBUTE_JSON_MAPPER = new ObjectMapper();
    // Вспомогательный метод для переиспользования JOIN/FETCH
    private static Join<Product, Category> categoryJoin(Root<Product> root, JoinType joinType) {
        for (var join : root.getJoins()) {
            if ("category".equals(join.getAttribute().getName())) {
                @SuppressWarnings("unchecked")
                var existing = (Join<Product, Category>) join;
                return existing;
            }
        }
        for (var fetch : root.getFetches()) {
            if ("category".equals(fetch.getAttribute().getName())) {
                @SuppressWarnings("unchecked")
                var existing = (Join<Product, Category>) fetch;
                return existing;
            }
        }
        return root.join("category", joinType);
    }

    public static Specification<Product> hasSearch(String search) {
        return (root, query, cb) -> {
            String normalized = SearchNormalizer.normalize(search);
            if (normalized.isBlank()) return null;
            String pattern = "%" + SearchNormalizer.escapeLike(normalized) + "%";

            // Применяем helper
            Join<Product, Category> category = categoryJoin(root, JoinType.LEFT);

            return cb.or(
                    cb.like(cb.lower(root.get("name")), pattern, '\\'),
                    cb.like(cb.lower(root.get("description")), pattern, '\\'),
                    cb.like(cb.lower(category.get("name")), pattern, '\\'));
        };
    }

    public static Specification<Product> relevanceOrder(String search) {
        return (root, query, cb) -> {
            String normalized = SearchNormalizer.normalize(search);
            if (normalized.isBlank() || Long.class.equals(query.getResultType()) || long.class.equals(query.getResultType())) {
                return null;
            }
            String pattern = "%" + SearchNormalizer.escapeLike(normalized) + "%";

            // Применяем helper
            Join<Product, Category> category = categoryJoin(root, JoinType.LEFT);

            var name = cb.lower(root.get("name"));
            var description = cb.lower(root.get("description"));
            var categoryName = cb.lower(category.get("name"));

            var relevance = cb.selectCase()
                    .when(cb.equal(name, normalized), 0)
                    .when(cb.like(name, SearchNormalizer.escapeLike(normalized) + "%", '\\'), 1)
                    .when(cb.like(name, pattern, '\\'), 2)
                    .when(cb.like(categoryName, pattern, '\\'), 3)
                    .when(cb.like(description, pattern, '\\'), 4)
                    .otherwise(5);

            query.orderBy(cb.asc(relevance), cb.desc(root.get("createdAt")));
            return null;
        };
    }

    public static Specification<Product> hasCategory(Long categoryId) {
        return (root, query, cb) -> {
            if (categoryId == null) return null;
            // Здесь root.get("category").get("id") оптимальнее, 
            // так как Hibernate использует внешнее поле category_id без лишнего JOIN
            return cb.equal(root.get("category").get("id"), categoryId);
        };
    }

    public static Specification<Product> hasAttribute(String expression) {
        return (root, query, cb) -> {
            if (expression == null || expression.isBlank() || !expression.contains(":")) return null;
            String[] parts = expression.split(":", 2);
            String key = parts[0].trim();
            String value = parts[1].trim();
            if (!key.matches("[A-Za-z][A-Za-z0-9_]{0,49}") || value.isBlank()) return null;
 
            String jsonFragment;
            try {
                // Jackson handles quoting/escaping correctly (unlike manual
                // string concatenation, which mishandles backslashes,
                // control characters, unicode, etc.)
                jsonFragment = ATTRIBUTE_JSON_MAPPER.writeValueAsString(Map.of(key, value));
            } catch (Exception e) {
                // Map.of(key, value) with String values can't actually fail
                // to serialize, but keep this defensive rather than silent.
                throw new IllegalStateException("Failed to build attribute filter JSON", e);
            }
 
            // Renders as: p1_0.attributes @> CAST(? AS jsonb)
            return cb.isTrue(cb.function(
                    "jsonb_contains",
                    Boolean.class,
                    root.get("attributes"),
                    cb.literal(jsonFragment)
            ));
        };
    }

    public static Specification<Product> hasBrands(String brands) {
        return (root, query, cb) -> {
            if (brands == null || brands.isBlank()) return null;
            var values = java.util.Arrays.stream(brands.split(","))
                    .map(String::trim).filter(value -> !value.isBlank())
                    .map(value -> value.toLowerCase(java.util.Locale.ROOT)).toList();
            return values.isEmpty() ? null : cb.lower(root.get("brand")).in(values);
        };
    }

    public static Specification<Product> priceBetween(BigDecimal min, BigDecimal max) {
        return (root, query, cb) -> {
            Predicate predicate = cb.conjunction();
            if (min != null) predicate = cb.and(predicate, cb.greaterThanOrEqualTo(root.get("price"), min));
            if (max != null) predicate = cb.and(predicate, cb.lessThanOrEqualTo(root.get("price"), max));
            return predicate;
        };
    }

    public static Specification<Product> isActiveOnly() {
        return (root, query, cb) -> cb.and(
                cb.isTrue(root.get("isActive")),
                cb.isNull(root.get("deletedAt")));
    }
}