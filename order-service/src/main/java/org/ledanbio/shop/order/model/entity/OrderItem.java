package org.ledanbio.shop.order.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Order line. Since the catalog domain split (plan step 5), the product is a
 * logical reference (productId) plus denormalized snapshots (name, image, price)
 * frozen at checkout time — no JPA relation to the products table, which is
 * owned by catalog-service.
 */
@Entity
@Table(name = "order_items", schema = "shop_orders")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "product_name_snapshot", nullable = false, length = 255)
    private String productNameSnapshot;

    @Column(name = "product_image_snapshot", length = 500)
    private String productImageSnapshot;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "snapshot_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal snapshotPrice;

    public BigDecimal getSubtotal() {
        return snapshotPrice.multiply(BigDecimal.valueOf(quantity));
    }
}