package org.ledanbio.shop.catalog.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.catalog.model.dto.CategoryResponse;
import org.ledanbio.shop.catalog.service.CategoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
@Tag(name = "Categories", description = "Публичный каталог категорий")
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    @Operation(summary = "Получить категории")
    @ApiResponse(responseCode = "200", description = "Список категорий успешно возвращён")
    public List<CategoryResponse> getAll() {
        return categoryService.getAllCategories();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить категорию по ID")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Категория успешно возвращена"),
            @ApiResponse(responseCode = "404", description = "Категория не найдена")})
    public CategoryResponse getById(@PathVariable Long id) {
        return categoryService.getCategoryById(id);
    }
}
