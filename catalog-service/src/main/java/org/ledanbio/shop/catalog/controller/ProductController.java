package org.ledanbio.shop.catalog.controller;


import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.catalog.model.dto.ProductFilterRequest;
import org.ledanbio.shop.catalog.model.dto.ProductResponse;
import org.ledanbio.shop.catalog.service.ProductService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@Tag(name = "Каталог товаров", description = "Публичные эндпоинты для просмотра товаров")
public class ProductController {

    private final ProductService productService;

    @GetMapping
    @Operation(summary = "Получить список товаров с фильтрацией")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Страница товаров"),
            @ApiResponse(responseCode = "400", description = "Ошибка параметров в RFC 7807")})
    public ResponseEntity<Page<ProductResponse>> getProducts(
            @Valid @ParameterObject ProductFilterRequest filter) {
        return ResponseEntity.ok(productService.getFilteredProducts(filter));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить товар по ID")
    @ApiResponse(responseCode = "404", description = "Товар не найден")
    public ResponseEntity<ProductResponse> getProduct(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    @PostMapping("/{id}/image")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Загрузить изображение товара")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Изображение загружено, URL возвращён"),
            @ApiResponse(responseCode = "400", description = "Недопустимый файл")})
    public ResponseEntity<Map<String, String>> uploadProductImage(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) throws IOException {

        String imageUrl = productService.uploadAndSetProductImage(id, file);

        return ResponseEntity.ok(Map.of("imageUrl", imageUrl));
    }
}
