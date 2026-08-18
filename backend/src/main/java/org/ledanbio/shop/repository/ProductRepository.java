package org.ledanbio.shop.repository;



import jakarta.transaction.Transactional;
import org.ledanbio.shop.model.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import org.ledanbio.shop.repository.projection.FilterOptionProjection;
import org.ledanbio.shop.repository.projection.PriceRangeProjection;

public interface ProductRepository extends
        JpaRepository<Product, Long>,
        JpaSpecificationExecutor<Product> {

    @Query("SELECT p FROM Product p WHERE p.deletedAt IS NULL AND p.id = :id")
    Optional<Product> findActiveById(@Param("id") Long id);

    @Query("SELECT p FROM Product p WHERE p.deletedAt IS NULL ORDER BY p.createdAt DESC")
    List<Product> findAllActive();

    // Для админки — возможность видеть ВСЕ товары, включая удаленные
    @Query("SELECT p FROM Product p ORDER BY p.createdAt DESC")
    Page<Product> findAllIncludingDeleted(Pageable pageable);

    @Modifying
    @Transactional
    @Query("UPDATE Product p SET p.stockQuantity = p.stockQuantity - :quantity " +
            "WHERE p.id = :productId AND p.deletedAt IS NULL AND p.stockQuantity >= :quantity")
    int decrementStock(@Param("productId") Long productId,
                       @Param("quantity") Integer quantity);

    @Modifying
    @Transactional
    @Query("UPDATE Product p SET p.stockQuantity = p.stockQuantity + :quantity " +
            "WHERE p.id = :productId")
    int incrementStock(@Param("productId") Long productId,
                       @Param("quantity") Integer quantity);

    @Query(value = "SELECT brand AS value, COUNT(*) AS count FROM products " +
            "WHERE is_active = true AND deleted_at IS NULL AND brand IS NOT NULL AND brand <> '' " +
            "AND (:categoryId IS NULL OR category_id = :categoryId) " +
            "GROUP BY brand ORDER BY count DESC, brand", nativeQuery = true)
    List<FilterOptionProjection> findBrandFacets(@Param("categoryId") Long categoryId);

    @Query(value = "SELECT CAST(category_id AS varchar) AS value, COUNT(*) AS count FROM products " +
            "WHERE is_active = true AND deleted_at IS NULL AND category_id IS NOT NULL " +
            "GROUP BY category_id ORDER BY count DESC", nativeQuery = true)
    List<FilterOptionProjection> findCategoryFacets();

    @Query(value = "SELECT MIN(price) AS min, MAX(price) AS max FROM products " +
            "WHERE is_active = true AND deleted_at IS NULL AND (:categoryId IS NULL OR category_id = :categoryId)", nativeQuery = true)
    PriceRangeProjection findPriceRange(@Param("categoryId") Long categoryId);

    @Query(value = "SELECT jsonb_extract_path_text(attributes, :attributeKey) AS value, COUNT(*) AS count " +
            "FROM products WHERE is_active = true AND deleted_at IS NULL " +
            "AND (:categoryId IS NULL OR category_id = :categoryId) " +
            "AND jsonb_extract_path_text(attributes, :attributeKey) IS NOT NULL " +
            "GROUP BY value ORDER BY count DESC, value", nativeQuery = true)
    List<FilterOptionProjection> findAttributeFacets(@Param("attributeKey") String attributeKey,
                                                      @Param("categoryId") Long categoryId);

}
