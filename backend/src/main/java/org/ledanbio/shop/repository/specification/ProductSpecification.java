package org.ledanbio.shop.repository.specification;


import jakarta.persistence.criteria.Predicate;
import org.ledanbio.shop.model.entity.Product;
import org.ledanbio.shop.service.SearchNormalizer;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;

public class ProductSpecification {

    public static Specification<Product> hasSearch(String search) {
        return (root, query, cb) -> {
            String normalized = SearchNormalizer.normalize(search);
            if (normalized.isBlank()) return null;
            String pattern = "%" + SearchNormalizer.escapeLike(normalized) + "%";
            var category = root.join("category", jakarta.persistence.criteria.JoinType.LEFT);
            return cb.or(
                    cb.like(cb.lower(root.get("name")), pattern, '\\'),
                    cb.like(cb.lower(root.get("description")), pattern, '\\'),
                    cb.like(cb.lower(category.get("name")), pattern, '\\'));
        };
    }

    public static Specification<Product> relevanceOrder(String search) {
        return (root, query, cb) -> {
            String normalized = SearchNormalizer.normalize(search);
            if (normalized.isBlank() || Long.class.equals(query.getResultType())) return null;
            String pattern = "%" + SearchNormalizer.escapeLike(normalized) + "%";
            var category = root.join("category", jakarta.persistence.criteria.JoinType.LEFT);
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
            var jsonValue = cb.function("jsonb_extract_path_text", String.class,
                    root.get("attributes"), cb.literal(key));
            return cb.equal(cb.lower(jsonValue), value.toLowerCase(java.util.Locale.ROOT));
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
