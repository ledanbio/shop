package org.ledanbio.shop.catalog.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.catalog.client.MediaClient;
import org.ledanbio.shop.catalog.mapper.ProductMapper;
import org.ledanbio.shop.catalog.model.dto.ProductFilterRequest;
import org.ledanbio.shop.catalog.model.dto.ProductRequest;
import org.ledanbio.shop.catalog.model.dto.ProductResponse;
import org.ledanbio.shop.catalog.model.entity.Product;
import org.ledanbio.shop.catalog.model.exception.ResourceNotFoundException;
import org.ledanbio.shop.catalog.repository.CategoryRepository;
import org.ledanbio.shop.catalog.repository.ProductRepository;
import org.ledanbio.shop.catalog.repository.specification.ProductSpecification;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductMapper productMapper;
    private final ProductAttributeValidator attributeValidator;
    private final MediaClient mediaClient;

    public Page<ProductResponse> getAllProductsForAdmin(Pageable pageable) {
        return productRepository.findAllIncludingDeleted(sanitizeAdminPageable(pageable))
                .map(productMapper::toResponse);
    }

    private Pageable sanitizeAdminPageable(Pageable pageable) {
        Set<String> allowed = Set.of(
                "id", "name", "price", "stockQuantity", "isActive", "createdAt", "deletedAt");
        Sort safeSort = Sort.by(pageable.getSort().stream()
                .filter(order -> allowed.contains(order.getProperty()))
                .map(order -> new Sort.Order(order.getDirection(), order.getProperty()))
                .toList());
        if (safeSort.isUnsorted()) {
            safeSort = Sort.by(Sort.Direction.DESC, "createdAt");
        }
        int safeSize = Math.min(Math.max(pageable.getPageSize(), 1), 100);
        return PageRequest.of(pageable.getPageNumber(), safeSize, safeSort);
    }

    @CacheEvict(value = "filters", allEntries = true)
    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        Product product = new Product();
        applyRequest(product, request);
        return productMapper.toResponse(productRepository.save(product));
    }

    @CacheEvict(value = "filters", allEntries = true)
    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Товар с ID " + id + " не найден"));
        applyRequest(product, request);
        return productMapper.toResponse(product);
    }

    @CacheEvict(value = "filters", allEntries = true)
    @Transactional
    public void softDeleteProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Товар с ID " + id + " не найден"));
        product.softDelete();
        product.setIsActive(false);
    }

    @CacheEvict(value = "filters", allEntries = true)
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
        product.setAttributes(request.attributes() == null ? Map.of() : request.attributes());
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

        Specification<Product> spec = Specification
                .where(ProductSpecification.isActiveOnly())
                .and(ProductSpecification.hasSearch(filter.getSearch()))
                .and(ProductSpecification.hasCategory(filter.getCategoryId()))
                .and(ProductSpecification.priceBetween(filter.getMinPrice(), filter.getMaxPrice()))
                .and(ProductSpecification.hasAttribute(filter.getAttribute()))
                .and(ProductSpecification.hasBrands(filter.getBrands()));

        if (filter.getSortBy() == null || filter.getSortBy().isBlank()) {
            spec = spec.and(ProductSpecification.relevanceOrder(filter.getSearch()));
        }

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
                .orElseThrow(() -> new ResourceNotFoundException("Товар с ID " + productId + " не найден"));

        String imageUrl = mediaClient.uploadImage(file);

        product.setImageUrl(imageUrl);
        log.info("Изображение успешно загружено для товара #{}: {}", productId, imageUrl);

        return imageUrl;
    }
}
