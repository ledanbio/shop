package org.ledanbio.shop.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ledanbio.shop.repository.ReviewRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReviewRatingScheduler {
    private final ReviewRepository reviewRepository;

    @Scheduled(cron = "${app.reviews.rating-cron:0 0 3 * * *}", zone = "${app.reviews.rating-zone:Europe/Moscow}")
    @Transactional
    public void refreshProductRatings() {
        int aggregated = reviewRepository.refreshRatingAggregates();
        int reset = reviewRepository.resetProductsWithoutReviews();
        log.info("Product ratings refreshed: aggregated={}, reset={}", aggregated, reset);
    }
}
