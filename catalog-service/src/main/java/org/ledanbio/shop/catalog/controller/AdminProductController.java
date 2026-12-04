package org.ledanbio.shop.catalog.controller;

import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.catalog.model.dto.ProductRequest;
import org.ledanbio.shop.catalog.model.dto.ProductResponse;
import org.ledanbio.shop.catalog.service.ProductService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/products")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin products", description = "CRUD товаров для администратора")
public class AdminProductController {

    private final ProductService productService;

    @GetMapping
    @Operation(summary = "Получить все товары, включая удалённые")
    @ApiResponse(responseCode = "200", description = "Страница товаров успешно возвращена")
    public Page<ProductResponse> getAllProducts(
            @Parameter(description = "Номер страницы", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Размер страницы от 1 до 100", example = "20")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Сортировка: id, name, price, stockQuantity, isActive, createdAt или deletedAt",
                    example = "createdAt,desc")
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        String[] sortParts = sort.split(",", 2);
        Sort.Direction direction = sortParts.length > 1 && "asc".equalsIgnoreCase(sortParts[1])
                ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(direction, sortParts[0]));
        return productService.getAllProductsForAdmin(pageable);
    }

    @PostMapping
    @Operation(summary = "Создать товар")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Товар создан и возвращён"),
            @ApiResponse(responseCode = "400", description = "Ошибка валидации товара")})
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.createProduct(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Изменить товар")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Товар изменён и возвращён"),
            @ApiResponse(responseCode = "404", description = "Товар не найден")})
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return productService.updateProduct(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Мягко удалить товар")
    @ApiResponse(responseCode = "204", description = "Товар помечен удалённым")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        productService.softDeleteProduct(id);
    }

    @PostMapping("/{id}/restore")
    @Operation(summary = "Восстановить товар")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Товар восстановлен и возвращён"),
            @ApiResponse(responseCode = "404", description = "Товар не найден")})
    public ProductResponse restore(@PathVariable Long id) {
        return productService.restoreProduct(id);
    }
}
