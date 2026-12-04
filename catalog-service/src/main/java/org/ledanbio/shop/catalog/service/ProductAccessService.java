package org.ledanbio.shop.catalog.service;

import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.catalog.model.entity.Product;
import org.ledanbio.shop.catalog.model.exception.InsufficientStockException;
import org.ledanbio.shop.catalog.model.exception.ResourceNotFoundException;
import org.ledanbio.shop.catalog.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ProductAccessService {

    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public Product requireActive(Long productId) {
        return findActive(productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Товар с ID " + productId + " не найден или удален"));
    }

    @Transactional(readOnly = true)
    public Optional<Product> findActive(Long productId) {
        return productRepository.findActiveById(productId);
    }

    @Transactional(readOnly = true)
    public List<Product> findByIds(Collection<Long> ids) {
        return productRepository.findAllActiveByIds(ids);
    }

    /**
     * Atomically decrements stock and fails when the requested quantity cannot
     * be satisfied (the internal {@code POST /internal/products/reserve-stock}).
     */
    @Transactional
    public void reserveStock(Long productId, Integer quantity) {
        int updatedRows = productRepository.decrementStock(productId, quantity);
        if (updatedRows == 0) {
            Product product = requireActive(productId);
            throw new InsufficientStockException("Недостаточно товара: " + product.getName());
        }
    }

    /**
     * Returns previously reserved stock (internal {@code POST /internal/products/release-stock}).
     */
    @Transactional
    public void releaseStock(Long productId, Integer quantity) {
        productRepository.incrementStock(productId, quantity);
    }
}
