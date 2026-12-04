package org.ledanbio.shop.review.model.entity;

import jakarta.persistence.*;
import lombok.*;
import org.ledanbio.shop.review.model.enums.ReviewStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Review owned by review-service (plan step 8).
 *
 * <p>Since user-service extraction (plan step 4) the author is a logical
 * {@code userId} plus a name snapshot — no JPA relation to the users table.
 * Since catalog-service extraction (plan step 5) the product is a logical
 * {@code productId} plus an {@code authorName}; active-product verification is
 * done through the catalog-service internal API at write time, and rating
 * aggregates are maintained asynchronously by catalog-service after consuming
 * {@code review.events}.</p>
 */
@Entity
@Table(name = "reviews", schema = "shop_reviews", uniqueConstraints = @UniqueConstraint(
        name = "uk_review_user_product_order", columnNames = {"user_id", "product_id", "order_id"}))
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class Review {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "author_name", length = 101)
    private String authorName;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(nullable = false)
    private Integer rating;

    @Column(length = 150)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String text;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private ReviewStatus status = ReviewStatus.PENDING;

    // Пока фотографии не принимаются API, но модель уже готова к будущему media storage.
    @ElementCollection
    @CollectionTable(name = "review_images", schema = "shop_reviews", joinColumns = @JoinColumn(name = "review_id"))
    @Column(name = "image_url", length = 500)
    @Builder.Default
    private List<String> imageUrls = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() { createdAt = updatedAt = LocalDateTime.now(); }
    @PreUpdate
    void onUpdate() { updatedAt = LocalDateTime.now(); }
}