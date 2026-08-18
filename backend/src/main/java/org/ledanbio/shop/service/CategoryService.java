package org.ledanbio.shop.service;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.handler.exception.ResourceNotFoundException;
import org.ledanbio.shop.mapper.CategoryMapper;
import org.ledanbio.shop.model.dto.CategoryResponse;
import org.ledanbio.shop.model.dto.CategoryRequest;
import org.ledanbio.shop.model.entity.Category;
import org.ledanbio.shop.repository.CategoryRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ledanbio.shop.handler.exception.BadRequestException;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    @CacheEvict(value = "categories", allEntries = true)
    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        Category category = Category.builder()
                .name(request.name())
                .description(request.description())
                .attributeSchema(request.attributeSchema() == null ? java.util.Map.of() : request.attributeSchema())
                .build();
        return categoryMapper.toResponse(categoryRepository.save(category));
    }

    @CacheEvict(value = "categories", allEntries = true)
    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Категория не найдена"));
        category.setName(request.name());
        category.setDescription(request.description());
        category.setAttributeSchema(request.attributeSchema() == null ? java.util.Map.of() : request.attributeSchema());
        return categoryMapper.toResponse(category);
    }

    @CacheEvict(value = "categories", allEntries = true)
    @Transactional
    public void delete(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Категория не найдена"));
        if (category.getProducts() != null && !category.getProducts().isEmpty()) {
            throw new BadRequestException("Нельзя удалить категорию, в которой есть товары");
        }
        categoryRepository.delete(category);
    }

    /**
     * Получение всех активных категорий.
     * Результат кэшируется в Redis под ключом "categories:all".
     * TTL настраивается в application.yml.
     */
    public List<CategoryResponse> getAllCategories() {
        log.info("Загрузка категорий из БД (cache miss)");
        List<Category> categories = categoryRepository.findAllByOrderByCreatedAtDesc();
        return categories.stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    public CategoryResponse getCategoryById(Long id) {
        log.info("Загрузка категории {} из БД (cache miss)", id);
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Категория не найдена"));
        return categoryMapper.toResponse(category);
    }

    @CacheEvict(value = "categories", allEntries = true)
    @Transactional
    public void invalidateCategoryCache() {
        log.info("Кэш категорий полностью очищен");
    }
}
