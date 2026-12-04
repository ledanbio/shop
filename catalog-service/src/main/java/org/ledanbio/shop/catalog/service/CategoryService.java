package org.ledanbio.shop.catalog.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.catalog.mapper.CategoryMapper;
import org.ledanbio.shop.catalog.model.dto.CategoryRequest;
import org.ledanbio.shop.catalog.model.dto.CategoryResponse;
import org.ledanbio.shop.catalog.model.entity.Category;
import org.ledanbio.shop.catalog.model.exception.BadRequestException;
import org.ledanbio.shop.catalog.model.exception.ResourceNotFoundException;
import org.ledanbio.shop.catalog.repository.CategoryRepository;
import org.ledanbio.shop.catalog.repository.ProductRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final CategoryMapper categoryMapper;

    @CacheEvict(value = {"categories", "filters"}, allEntries = true)
    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        Category category = Category.builder()
                .name(request.name())
                .description(request.description())
                .attributeSchema(request.attributeSchema() == null ? Map.of() : request.attributeSchema())
                .build();
        return categoryMapper.toResponse(categoryRepository.save(category));
    }

    @CacheEvict(value = {"categories", "filters"}, allEntries = true)
    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Категория не найдена"));
        category.setName(request.name());
        category.setDescription(request.description());
        category.setAttributeSchema(request.attributeSchema() == null ? Map.of() : request.attributeSchema());
        return categoryMapper.toResponse(category);
    }

    @CacheEvict(value = {"categories", "filters"}, allEntries = true)
    @Transactional
    public void delete(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Категория не найдена"));

        if (productRepository.existsByCategoryIdAndDeletedAtIsNull(id)) {
            throw new BadRequestException("Нельзя удалить категорию, в которой есть товары");
        }
        categoryRepository.delete(category);
    }

    @Cacheable(value = "categories", key = "'all'")
    public List<CategoryResponse> getAllCategories() {
        log.info("Загрузка категорий из БД (cache miss)");
        List<Category> categories = categoryRepository.findAllByOrderByCreatedAtDesc();
        return categories.stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    @Cacheable(value = "categories", key = "#id")
    public CategoryResponse getCategoryById(Long id) {
        log.info("Загрузка категории {} из БД (cache miss)", id);
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Категория не найдена"));
        return categoryMapper.toResponse(category);
    }

    @CacheEvict(value = {"categories", "filters"}, allEntries = true)
    @Transactional
    public void invalidateCategoryCache() {
        log.info("Кэш категорий полностью очищен");
    }
}
