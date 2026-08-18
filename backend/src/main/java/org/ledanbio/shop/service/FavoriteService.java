package org.ledanbio.shop.service;

import lombok.RequiredArgsConstructor;
import org.ledanbio.shop.handler.exception.ResourceNotFoundException;
import org.ledanbio.shop.model.dto.FavoriteResponse;
import org.ledanbio.shop.model.entity.Favorite;
import org.ledanbio.shop.model.entity.Product;
import org.ledanbio.shop.model.entity.User;
import org.ledanbio.shop.repository.FavoriteRepository;
import org.ledanbio.shop.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FavoriteService {
    private final FavoriteRepository favoriteRepository;
    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public Page<FavoriteResponse> getFavorites(User user, Pageable pageable) {
        return favoriteRepository.findActiveByUserId(user.getId(), pageable).map(this::toResponse);
    }

    @Transactional
    public void add(User user, Long productId) {
        Product product = productRepository.findActiveById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Товар не найден"));
        if (!favoriteRepository.existsByUserIdAndProductId(user.getId(), productId)) {
            favoriteRepository.save(Favorite.builder().user(user).product(product).build());
        }
    }

    @Transactional
    public void remove(User user, Long productId) {
        favoriteRepository.findByUserIdAndProductId(user.getId(), productId)
                .ifPresent(favoriteRepository::delete);
    }

    private FavoriteResponse toResponse(Favorite favorite) {
        Product p = favorite.getProduct();
        return new FavoriteResponse(p.getId(), p.getName(), p.getPrice(), p.getImageUrl(),
                p.getCategory() == null ? null : p.getCategory().getName());
    }
}
