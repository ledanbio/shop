package org.ledanbio.shop.catalog.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.catalog.model.entity.Product;
import org.ledanbio.shop.catalog.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Applies product rating aggregates derived by review-service (plan step 8).
 *
 * <p>review-service is the owner of {@code shop_reviews.reviews} and computes
 * the APPROVED aggregate in the same transaction as the moderation change; it
 * ships {@code ratingAverage} + {@code reviewsCount} inside the rating event.
 * catalog-service never reads shop_reviews — it only stores the derived values
 * on the product.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RatingUpdateService {

    private final ProductRepository productRepository;

    @Transactional
    public void applyRating(Long productId, double ratingAverage, long reviewsCount) {
        productRepository.findById(productId).ifPresentOrElse(product -> {
            BigDecimal average = BigDecimal.valueOf(ratingAverage).setScale(2, RoundingMode.HALF_UP);
            product.setRatingAverage(average);
            product.setReviewsCount((int) reviewsCount);
            product.setRatingUpdatedAt(LocalDateTime.now());
            log.debug("Product {} rating updated: average={}, count={}", productId, average, reviewsCount);
        }, () -> log.warn("Rating event for unknown product {} ignored", productId));
    }
}