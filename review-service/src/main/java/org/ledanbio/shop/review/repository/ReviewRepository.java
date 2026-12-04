package org.ledanbio.shop.review.repository;

import org.ledanbio.shop.review.model.entity.Review;
import org.ledanbio.shop.review.model.enums.ReviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    Page<Review> findByProductIdAndStatusOrderByCreatedAtDesc(Long productId, ReviewStatus status, Pageable pageable);

    boolean existsByUserIdAndProductIdAndOrderId(Long userId, Long productId, Long orderId);

    @Query("SELECT COUNT(r) > 0 FROM Review r WHERE r.productId = :productId AND r.status = :status")
    boolean existsApproved(@Param("productId") Long productId, @Param("status") ReviewStatus status);

    /**
     * Recomputes the rating aggregate of a product from APPROVED reviews. This is
     * the source-of-truth aggregate that review-service ships to catalog-service
     * inside rating events (plan step 8) — catalog never reads shop_reviews.
     */
    @Query("SELECT AVG(r.rating) AS averageRating, COUNT(r) AS reviewCount FROM Review r " +
            "WHERE r.productId = :productId AND r.status = :status")
    RatingAggregate findAggregateByProductIdAndStatus(@Param("productId") Long productId,
                                                      @Param("status") ReviewStatus status);

    interface RatingAggregate {
        Double getAverageRating();

        Long getReviewCount();
    }
}