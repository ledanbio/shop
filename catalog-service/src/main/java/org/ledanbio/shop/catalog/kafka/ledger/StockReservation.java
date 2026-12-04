package org.ledanbio.shop.catalog.kafka.ledger;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Stock reservation ledger for the checkout saga (plan step 7).
 *
 * <p>When catalog reserves stock for an order it records how much was reserved
 * per product. Compensation ({@code OrderCompensationRequested}) releases
 * exactly the reserved quantities, protecting against double-release and
 * making {@code StockReleased} events precise. Rows are written in the same
 * transaction as the atomic stock decrement, so a rolled-back reserve never
 * leaves a ledger entry.</p>
 */
@Entity
@Table(name = "stock_reservations", schema = "shop_catalog",
        uniqueConstraints = @UniqueConstraint(name = "uk_stock_reservation", columnNames = {"order_id", "product_id"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}