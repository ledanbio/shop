package org.ledanbio.shop.catalog.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.catalog.model.dto.ProductFiltersResponse;
import org.ledanbio.shop.catalog.service.ProductFilterService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/products/filters")
@RequiredArgsConstructor
@Tag(name = "Product filters", description = "Фильтры каталога с количеством доступных товаров")
public class ProductFilterController {
    private final ProductFilterService productFilterService;

    @GetMapping
    @Operation(summary = "Получить фильтры каталога")
    @ApiResponse(responseCode = "200", description = "Фильтры, бренды, категории и counts возвращены")
    public ProductFiltersResponse getFilters(
            @Parameter(description = "Ограничить counts выбранной категорией", example = "3")
            @RequestParam(required = false) Long categoryId) {
        return productFilterService.getFilters(categoryId);
    }
}
