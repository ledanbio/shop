package org.ledanbio.shop.cart.service;

import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.cart.client.CatalogClient;
import org.ledanbio.shop.cart.client.ProductInfo;
import org.ledanbio.shop.cart.model.dto.FavoriteResponse;
import org.ledanbio.shop.cart.model.entity.Favorite;
import org.ledanbio.shop.cart.model.exception.ResourceNotFoundException;
import org.ledanbio.shop.cart.repository.FavoriteRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final CatalogClient catalogClient;

    @Transactional(readOnly = true)
    public Page<FavoriteResponse> getFavorites(Long userId, Pageable pageable) {
        Page<Favorite> favorites = favoriteRepository.findByUserId(userId, pageable);
        if (favorites.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, favorites.getTotalElements());
        }

        List<Long> productIds = favorites.getContent().stream()
                .map(Favorite::getProductId)
                .filter(Objects::nonNull)
                .toList();

        // Single batch request to catalog instead of N lookups (plan step 6).
        Map<Long, ProductInfo> products = catalogClient.findByIds(productIds);

        List<FavoriteResponse> content = favorites.getContent().stream()
                .map(f -> toResponse(f, products.get(f.getProductId())))
                .filter(Objects::nonNull)
                .toList();

        return new PageImpl<>(content, pageable, favorites.getTotalElements());
    }

    @Transactional
    public void add(Long userId, Long productId) {
        requireActive(productId);
        if (!favoriteRepository.existsByUserIdAndProductId(userId, productId)) {
            favoriteRepository.save(Favorite.builder().userId(userId).productId(productId).build());
        }
    }

    @Transactional
    public void remove(Long userId, Long productId) {
        favoriteRepository.findByUserIdAndProductId(userId, productId)
                .ifPresent(favoriteRepository::delete);
    }

    private void requireActive(Long productId) {
        ProductInfo product = catalogClient.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Товар с ID " + productId + " не найден или удален"));
        if (product.isActive() != null && !product.isActive()) {
            throw new ResourceNotFoundException("Товар с ID " + productId + " не активен");
        }
    }

    private FavoriteResponse toResponse(Favorite favorite, ProductInfo product) {
        if (product == null) {
            // Product deleted/hidden in catalog — drop the stale favorite at read time.
            favoriteRepository.delete(favorite);
            return null;
        }
        return new FavoriteResponse(product.id(), product.name(), product.price(),
                product.imageUrl(), product.categoryName());
    }
}