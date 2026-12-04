package org.ledanbio.shop.catalog.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.catalog.mapper.ProductMapper;
import org.ledanbio.shop.catalog.model.dto.ProductResponse;
import org.ledanbio.shop.catalog.model.dto.StockOperationResponse;
import org.ledanbio.shop.catalog.model.dto.StockReleaseRequest;
import org.ledanbio.shop.catalog.model.dto.StockReserveRequest;
import org.ledanbio.shop.catalog.model.entity.Product;
import org.ledanbio.shop.catalog.service.ProductAccessService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/internal/products")
@RequiredArgsConstructor
@Tag(name = "Internal Products API", description = "Внутренний межсервисный API для доступа к товарам и управлению стоком")
public class InternalProductController {

    private final ProductAccessService productAccessService;
    private final ProductMapper productMapper;

    @GetMapping("/{id}")
    @Operation(summary = "Получить активный товар по ID (внутренний API)")
    public ResponseEntity<ProductResponse> getProductById(@PathVariable Long id) {
        Product product = productAccessService.requireActive(id);
        return ResponseEntity.ok(productMapper.toResponse(product));
    }

    @GetMapping
    @Operation(summary = "Пакетное получение товаров по ID (внутренний API)")
    public ResponseEntity<List<ProductResponse>> getProductsByIds(@RequestParam List<Long> ids) {
        List<Product> products = productAccessService.findByIds(ids);
        List<ProductResponse> responses = products.stream()
                .map(productMapper::toResponse)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @PostMapping("/reserve-stock")
    @Operation(summary = "Атомарное резервирование стока (внутренний API)")
    public ResponseEntity<StockOperationResponse> reserveStock(@Valid @RequestBody StockReserveRequest request) {
        log.info("Запрос на резервирование стока: productId={}, qty={}", request.productId(), request.quantity());
        productAccessService.reserveStock(request.productId(), request.quantity());
        Product product = productAccessService.requireActive(request.productId());
        return ResponseEntity.ok(new StockOperationResponse(
                product.getId(),
                true,
                product.getStockQuantity(),
                "Сток успешно зарезервирован"
        ));
    }

    @PostMapping("/release-stock")
    @Operation(summary = "Возврат / освобождение зарезервированного стока (внутренний API)")
    public ResponseEntity<StockOperationResponse> releaseStock(@Valid @RequestBody StockReleaseRequest request) {
        log.info("Запрос на возврат стока: productId={}, qty={}", request.productId(), request.quantity());
        productAccessService.releaseStock(request.productId(), request.quantity());
        Product product = productAccessService.requireActive(request.productId());
        return ResponseEntity.ok(new StockOperationResponse(
                product.getId(),
                true,
                product.getStockQuantity(),
                "Сток успешно освобожден"
        ));
    }
}
