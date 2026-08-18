package org.ledanbio.shop.service;

import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.model.dto.*;
import org.ledanbio.shop.model.entity.Category;
import org.ledanbio.shop.repository.CategoryRepository;
import org.ledanbio.shop.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductFilterService {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public ProductFiltersResponse getFilters(Long categoryId) {
        Map<Long, String> categoryNames = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));
        List<FilterOptionResponse> categories = productRepository.findCategoryFacets().stream()
                .map(option -> new FilterOptionResponse(option.getValue(),
                        categoryNames.getOrDefault(Long.valueOf(option.getValue()), option.getValue()), option.getCount()))
                .toList();
        List<FilterOptionResponse> brands = productRepository.findBrandFacets(categoryId).stream()
                .map(option -> new FilterOptionResponse(option.getValue(), option.getValue(), option.getCount())).toList();
        var range = productRepository.findPriceRange(categoryId);

        Category category = categoryId == null ? null : categoryRepository.findById(categoryId).orElse(null);
        List<AttributeFilterResponse> attributes = category == null ? List.of() : attributeFilters(category, categoryId);
        return new ProductFiltersResponse(categories, brands,
                new PriceRangeResponse(range == null ? null : range.getMin(), range == null ? null : range.getMax()), attributes);
    }

    private List<AttributeFilterResponse> attributeFilters(Category category, Long categoryId) {
        Object fieldsObject = category.getAttributeSchema().get("fields");
        if (!(fieldsObject instanceof Map<?, ?> fields)) return List.of();
        return fields.entrySet().stream().map(entry -> {
            String key = String.valueOf(entry.getKey());
            Map<?, ?> definition = entry.getValue() instanceof Map<?, ?> map ? map : Map.of();
            String label = String.valueOf(definition.containsKey("label") ? definition.get("label") : key);
            String type = String.valueOf(definition.containsKey("type") ? definition.get("type") : "string");
            String unit = definition.get("unit") == null ? null : String.valueOf(definition.get("unit"));
            List<FilterOptionResponse> options = productRepository.findAttributeFacets(key, categoryId).stream()
                    .map(option -> new FilterOptionResponse(option.getValue(), option.getValue(), option.getCount())).toList();
            Double min = definition.get("min") instanceof Number n ? n.doubleValue() : null;
            Double max = definition.get("max") instanceof Number n ? n.doubleValue() : null;
            return new AttributeFilterResponse(key, label, type, unit, options, min, max);
        }).toList();
    }
}
