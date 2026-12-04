package org.ledanbio.shop.catalog.service;

import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.catalog.model.dto.AttributeFilterResponse;
import org.ledanbio.shop.catalog.model.dto.FilterOptionResponse;
import org.ledanbio.shop.catalog.model.dto.PriceRangeResponse;
import org.ledanbio.shop.catalog.model.dto.ProductFiltersResponse;
import org.ledanbio.shop.catalog.model.entity.Category;
import org.ledanbio.shop.catalog.repository.CategoryRepository;
import org.ledanbio.shop.catalog.repository.ProductRepository;
import org.ledanbio.shop.catalog.repository.projection.AttributeFacetProjection;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductFilterService {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    @Cacheable(value = "filters", key = "#categoryId != null ? #categoryId : 'all'")
    @Transactional(readOnly = true)
    public ProductFiltersResponse getFilters(Long categoryId) {
        // 1. Категории получают сразу id, name и count без categoryRepository.findAll()
        List<FilterOptionResponse> categories = productRepository.findCategoryFacets().stream()
                .map(cat -> new FilterOptionResponse(cat.getId(), cat.getName(), cat.getCount()))
                .toList();

        // 2. Бренды и Цены
        List<FilterOptionResponse> brands = productRepository.findBrandFacets(categoryId).stream()
                .map(opt -> new FilterOptionResponse(opt.getValue(), opt.getValue(), opt.getCount()))
                .toList();

        var range = productRepository.findPriceRange(categoryId);
        PriceRangeResponse priceRange = range == null ? null : new PriceRangeResponse(range.getMin(), range.getMax());

        // 3. Динамические атрибуты
        Category category = categoryId == null ? null : categoryRepository.findById(categoryId).orElse(null);
        List<AttributeFilterResponse> attributes = category == null ? List.of() : attributeFilters(category, categoryId);

        return new ProductFiltersResponse(categories, brands, priceRange, attributes);
    }

    private List<AttributeFilterResponse> attributeFilters(Category category, Long categoryId) {
        if (category.getAttributeSchema() == null) {
        return List.of();
}
        Object fieldsObject = category.getAttributeSchema().get("fields");
        if (!(fieldsObject instanceof Map<?, ?> fields) || fields.isEmpty()) return List.of();

        List<String> keys = fields.keySet().stream().map(String::valueOf).toList();

        // Делаем 1 пакетный запрос в БД для всех ключей
        List<AttributeFacetProjection> rawFacets = productRepository.findAllAttributeFacets(keys, categoryId);

        // Группируем результаты по названию ключа (например "color" -> [Red: 10, Blue: 5])
        Map<String, List<FilterOptionResponse>> facetsByKey = rawFacets.stream()
                .collect(Collectors.groupingBy(
                        AttributeFacetProjection::getKey,
                        Collectors.mapping(
                                f -> new FilterOptionResponse(f.getValue(), f.getValue(), f.getCount()),
                                Collectors.toList()
                        )
                ));

        // Собираем итоговый DTO
        return fields.entrySet().stream().map(entry -> {
                String key = String.valueOf(entry.getKey());
                @SuppressWarnings("unchecked")
                Map<String, Object> definition = entry.getValue() instanceof Map<?, ?> map 
                        ? (Map<String, Object>) map 
                        : Map.of();

                String label = String.valueOf(definition.getOrDefault("label", key));
                String type = String.valueOf(definition.getOrDefault("type", "string"));
                String unit = definition.get("unit") == null ? null : String.valueOf(definition.get("unit"));

                List<FilterOptionResponse> options = facetsByKey.getOrDefault(key, List.of());

                Double min = definition.get("min") instanceof Number n ? n.doubleValue() : null;
                Double max = definition.get("max") instanceof Number n ? n.doubleValue() : null;

                return new AttributeFilterResponse(key, label, type, unit, options, min, max);
        }).toList();
    }
}
