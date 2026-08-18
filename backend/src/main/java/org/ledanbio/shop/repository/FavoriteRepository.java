package org.ledanbio.shop.repository;

import org.ledanbio.shop.model.entity.Favorite;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {
    boolean existsByUserIdAndProductId(Long userId, Long productId);
    Optional<Favorite> findByUserIdAndProductId(Long userId, Long productId);

    @Query("SELECT f FROM Favorite f JOIN FETCH f.product p WHERE f.user.id = :userId AND p.deletedAt IS NULL AND p.isActive = true")
    Page<Favorite> findActiveByUserId(@Param("userId") Long userId, Pageable pageable);
}
