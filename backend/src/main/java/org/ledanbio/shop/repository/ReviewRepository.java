package org.ledanbio.shop.repository;

import org.ledanbio.shop.model.entity.Review;
import org.ledanbio.shop.model.enums.ReviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    @Modifying
    @Transactional
    @Query(value = "WITH aggregates AS (" +
            "SELECT product_id, AVG(rating)::numeric(3,2) AS average_rating, COUNT(*) AS review_count " +
            "FROM reviews WHERE status = 'APPROVED' GROUP BY product_id) " +
            "UPDATE products p SET rating_average = a.average_rating, reviews_count = a.review_count, rating_updated_at = CURRENT_TIMESTAMP " +
            "FROM aggregates a WHERE p.id = a.product_id", nativeQuery = true)
    int refreshRatingAggregates();

    @Modifying
    @Transactional
    @Query(value = "UPDATE products p SET rating_average = 0, reviews_count = 0, rating_updated_at = CURRENT_TIMESTAMP " +
            "WHERE NOT EXISTS (SELECT 1 FROM reviews r WHERE r.product_id = p.id AND r.status = 'APPROVED')", nativeQuery = true)
    int resetProductsWithoutReviews();
    Page<Review> findByProductIdAndStatusOrderByCreatedAtDesc(Long productId, ReviewStatus status, Pageable pageable);

    @Query("SELECT COUNT(oi) > 0 FROM OrderItem oi WHERE oi.order.id = :orderId " +
            "AND oi.order.user.id = :userId AND oi.product.id = :productId " +
            "AND oi.order.status = org.ledanbio.shop.model.enums.OrderStatus.DELIVERED")
    boolean hasDeliveredProduct(@Param("orderId") Long orderId, @Param("userId") Long userId,
                                @Param("productId") Long productId);

    boolean existsByUserIdAndProductIdAndOrderId(Long userId, Long productId, Long orderId);
}
