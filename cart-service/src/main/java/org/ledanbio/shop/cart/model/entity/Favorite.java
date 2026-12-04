package org.ledanbio.shop.cart.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Favorite owned by cart domain. The owner is a logical {@code userId} and
 * {@code productId} is a logical reference to catalog — no JPA relation to the
 * users or products tables, as they live in different schemas/services.
 */
@Entity
@Table(name = "favorites", schema = "shop_cart",
        uniqueConstraints = @UniqueConstraint(name = "uk_favorites_user_product", columnNames = {"user_id", "product_id"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Favorite {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() { createdAt = LocalDateTime.now(); }
}