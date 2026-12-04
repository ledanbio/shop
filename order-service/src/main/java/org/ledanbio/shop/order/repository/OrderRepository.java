package org.ledanbio.shop.order.repository;

import org.ledanbio.shop.order.model.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query("SELECT DISTINCT o FROM Order o " +
            "LEFT JOIN FETCH o.items i " +
            "WHERE o.userId = :userId ORDER BY o.createdAt DESC")
    List<Order> findByUserIdWithItems(@Param("userId") Long userId);

    @Query("SELECT o.id FROM Order o WHERE o.userId = :userId ORDER BY o.createdAt DESC")
    Page<Long> findIdsByUserId(@Param("userId") Long userId, Pageable pageable);

    @Query("SELECT o.id FROM Order o ORDER BY o.createdAt DESC")
    Page<Long> findIdsForAdmin(Pageable pageable);

    @Query("SELECT DISTINCT o FROM Order o " +
            "LEFT JOIN FETCH o.items i " +
            "WHERE o.id IN :ids")
    List<Order> findAllWithItemsByIds(@Param("ids") List<Long> ids);

    @Query("SELECT DISTINCT o FROM Order o " +
            "LEFT JOIN FETCH o.items i " +
            "WHERE o.id = :id")
    Optional<Order> findByIdWithItems(@Param("id") Long id);

    /**
     * Verifies the user owns a DELIVERED order containing the given product.
     * Exposed to review-service through {@code GET /internal/orders/delivered}.
     */
    @Query("SELECT COUNT(oi) > 0 FROM OrderItem oi WHERE oi.order.id = :orderId " +
            "AND oi.order.userId = :userId AND oi.productId = :productId " +
            "AND oi.order.status = org.ledanbio.shop.order.model.enums.OrderStatus.DELIVERED")
    boolean hasDeliveredProduct(@Param("orderId") Long orderId, @Param("userId") Long userId,
                                @Param("productId") Long productId);
}