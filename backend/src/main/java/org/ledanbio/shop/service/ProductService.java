package org.ledanbio.shop.service;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.handler.exception.ResourceNotFoundException;
import org.ledanbio.shop.mapper.ProductMapper;
import org.ledanbio.shop.model.dto.ProductRequest;
import org.ledanbio.shop.model.dto.ProductFilterRequest;
import org.ledanbio.shop.model.dto.ProductResponse;
import org.ledanbio.shop.model.entity.Product;
import org.ledanbio.shop.repository.ProductRepository;
import org.ledanbio.shop.repository.CategoryRepository;
import org.ledanbio.shop.repository.specification.ProductSpecification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductMapper productMapper;
    private final ProductAttributeValidator attributeValidator;
    private final FileStorageService fileStorageService;

    public Page<ProductResponse> getAllProductsForAdmin(org.springframework.data.domain.Pageable pageable) {
        return productRepository.findAllIncludingDeleted(sanitizeAdminPageable(pageable)).map(productMapper::toResponse);
    }

    private Pageable sanitizeAdminPageable(Pageable pageable) {
        java.util.Set<String> allowed = java.util.Set.of(
                "id", "name", "price", "stockQuantity", "isActive", "createdAt", "deletedAt");
        Sort safeSort = Sort.by(pageable.getSort().stream()
                .filter(order -> allowed.contains(order.getProperty()))
                .map(order -> new Sort.Order(order.getDirection(), order.getProperty()))
                .toList());
        if (safeSort.isUnsorted()) {
            safeSort = Sort.by(Sort.Direction.DESC, "createdAt");
        }
        int safeSize = Math.min(Math.max(pageable.getPageSize(), 1), 100);
        return org.springframework.data.domain.PageRequest.of(pageable.getPageNumber(), safeSize, safeSort);
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        Product product = new Product();
        applyRequest(product, request);
        return productMapper.toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Товар с ID " + id + " не найден"));
        applyRequest(product, request);
        return productMapper.toResponse(product);
    }

    @Transactional
    public void softDeleteProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Товар с ID " + id + " не найден"));
        product.softDelete();
        product.setIsActive(false);
    }

    @Transactional
    public ProductResponse restoreProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Товар с ID " + id + " не найден"));
        product.restore();
        product.setIsActive(true);
        return productMapper.toResponse(product);
    }

    private void applyRequest(Product product, ProductRequest request) {
        product.setName(request.name());
        product.setSku(request.sku());
        product.setSlug(request.slug());
        product.setBrand(request.brand());
        product.setModel(request.model());
        product.setBarcode(request.barcode());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setOldPrice(request.oldPrice());
        product.setStockQuantity(request.stockQuantity());
        product.setLowStockThreshold(request.lowStockThreshold() == null ? 5 : request.lowStockThreshold());
        product.setWeightGrams(request.weightGrams());
        product.setWarrantyMonths(request.warrantyMonths());
        product.setCountryOfOrigin(request.countryOfOrigin());
        product.setCategory(categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Категория не найдена")));
        attributeValidator.validate(request.attributes(), product.getCategory().getAttributeSchema());
        product.setAttributes(request.attributes() == null ? java.util.Map.of() : request.attributes());
        if (request.isActive() != null) {
            product.setIsActive(request.isActive());
        } else if (product.getIsActive() == null) {
            product.setIsActive(true);
        }
        if (request.isOnSale() != null) product.setIsOnSale(request.isOnSale());
        if (request.isFeatured() != null) product.setIsFeatured(request.isFeatured());
    }

    public Page<ProductResponse> getFilteredProducts(ProductFilterRequest filter) {
        log.debug("Фильтрация товаров: {}", filter);

        // Собираем спецификации в цепочку AND
        Specification<Product> spec = Specification
                .where(ProductSpecification.isActiveOnly())
                .and(ProductSpecification.hasSearch(SearchNormalizer.normalize(filter.getSearch())))
                .and(ProductSpecification.hasCategory(filter.getCategoryId()))
                .and(ProductSpecification.priceBetween(filter.getMinPrice(), filter.getMaxPrice()))
                .and(ProductSpecification.hasAttribute(filter.getAttribute()))
                .and(ProductSpecification.hasBrands(filter.getBrands()));

        if (filter.getSortBy() == null || filter.getSortBy().isBlank()) {
            spec = spec.and(ProductSpecification.relevanceOrder(filter.getSearch()));
        }

        // Настраиваем сортировку
        Sort sort = parseSort(filter.getSortBy(), filter.getSearch());
        PageRequest pageRequest = PageRequest.of(filter.getPage(), filter.getSize(), sort);

        Page<Product> products = productRepository.findAll(spec, pageRequest);

        return products.map(productMapper::toResponse);
    }

    public ProductResponse getProductById(Long id) {
        Product product = productRepository.findById(id)
                .filter(Product::getIsActive)
                .orElseThrow(() -> new ResourceNotFoundException("Товар с ID " + id + " не найден или неактивен"));
        return productMapper.toResponse(product);
    }

    private Sort parseSort(String sortBy, String search) {
        if (sortBy == null || sortBy.isBlank()) {
            return SearchNormalizer.normalize(search).isBlank()
                    ? Sort.by(Sort.Direction.DESC, "createdAt")
                    : Sort.unsorted();
        }

        return switch (sortBy) {
            case "price_asc" -> Sort.by(Sort.Direction.ASC, "price");
            case "price_desc" -> Sort.by(Sort.Direction.DESC, "price");
            case "name" -> Sort.by(Sort.Direction.ASC, "name");
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
    }

    @Transactional
    public String uploadAndSetProductImage(Long productId, MultipartFile file) throws IOException {

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Товар с ID " + productId + " не найден"));

        String imageUrl = fileStorageService.storeFile(file);


        product.setImageUrl(imageUrl);
        productRepository.save(product);

        log.info("Изображение успешно загружено для товара #{}: {}", productId, imageUrl);

        return imageUrl;
    }
}
