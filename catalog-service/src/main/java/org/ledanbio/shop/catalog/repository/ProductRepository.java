package org.ledanbio.shop.catalog.repository;

import jakarta.transaction.Transactional;
import org.ledanbio.shop.catalog.model.entity.Product;
import org.ledanbio.shop.catalog.repository.projection.AttributeFacetProjection;
import org.ledanbio.shop.catalog.repository.projection.CategoryFacetProjection;
import org.ledanbio.shop.catalog.repository.projection.FilterOptionProjection;
import org.ledanbio.shop.catalog.repository.projection.PriceRangeProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends
        JpaRepository<Product, Long>,
        JpaSpecificationExecutor<Product> {

    boolean existsByCategoryIdAndDeletedAtIsNull(Long categoryId);

    @Override
    @EntityGraph(attributePaths = {"category"})
    Optional<Product> findById(Long id);

    

    @Override
    @EntityGraph(attributePaths = {"category"})
    Page<Product> findAll(Specification<Product> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"category"})
    @Query("SELECT p FROM Product p WHERE p.deletedAt IS NULL AND p.id = :id")
    Optional<Product> findActiveById(@Param("id") Long id);

    @EntityGraph(attributePaths = {"category"})
    @Query("SELECT p FROM Product p WHERE p.deletedAt IS NULL AND p.id IN :ids")
    List<Product> findAllActiveByIds(@Param("ids") Collection<Long> ids);

    @EntityGraph(attributePaths = {"category"})
    @Query("SELECT p FROM Product p WHERE p.deletedAt IS NULL ORDER BY p.createdAt DESC")
    List<Product> findAllActive();

    @EntityGraph(attributePaths = {"category"})
    @Query("SELECT p FROM Product p ORDER BY p.createdAt DESC")
    Page<Product> findAllIncludingDeleted(Pageable pageable);

    @Modifying
    @Transactional
    @Query("UPDATE Product p SET p.stockQuantity = p.stockQuantity - :quantity " +
            "WHERE p.id = :productId AND p.deletedAt IS NULL AND p.stockQuantity >= :quantity")
    int decrementStock(@Param("productId") Long productId, @Param("quantity") Integer quantity);

    @Modifying
    @Transactional
    @Query("UPDATE Product p SET p.stockQuantity = p.stockQuantity + :quantity WHERE p.id = :productId")
    int incrementStock(@Param("productId") Long productId, @Param("quantity") Integer quantity);

    @Query(value = "SELECT brand AS value, COUNT(*) AS count FROM shop_catalog.products " +
            "WHERE is_active = true AND deleted_at IS NULL AND brand IS NOT NULL AND brand <> '' " +
            "AND (:categoryId IS NULL OR category_id = :categoryId) " +
            "GROUP BY brand ORDER BY count DESC, brand", nativeQuery = true)
    List<FilterOptionProjection> findBrandFacets(@Param("categoryId") Long categoryId);

    // JOIN с таблицей категорий за один запрос
    @Query(value = "SELECT CAST(c.id AS varchar) AS id, c.name AS name, COUNT(p.id) AS count " +
            "FROM shop_catalog.products p " +
            "JOIN shop_catalog.categories c ON p.category_id = c.id " +
            "WHERE p.is_active = true AND p.deleted_at IS NULL " +
            "GROUP BY c.id, c.name ORDER BY count DESC", nativeQuery = true)
    List<CategoryFacetProjection> findCategoryFacets();

    @Query(value = "SELECT MIN(price) AS min, MAX(price) AS max FROM shop_catalog.products " +
            "WHERE is_active = true AND deleted_at IS NULL AND (:categoryId IS NULL OR category_id = :categoryId)", nativeQuery = true)
    PriceRangeProjection findPriceRange(@Param("categoryId") Long categoryId);

    // Выборка ВСЕХ атрибутов пакетом за один SQL-запрос
    @Query(value = "SELECT kv.key AS key, kv.value AS value, COUNT(*) AS count " +
            "FROM shop_catalog.products p, jsonb_each_text(p.attributes) kv " +
            "WHERE p.is_active = true AND p.deleted_at IS NULL " +
            "AND (:categoryId IS NULL OR p.category_id = :categoryId) " +
            "AND kv.key IN (:keys) " +
            "GROUP BY kv.key, kv.value " +
            "ORDER BY kv.key, count DESC, kv.value", nativeQuery = true)
    List<AttributeFacetProjection> findAllAttributeFacets(@Param("keys") Collection<String> keys,
                                                          @Param("categoryId") Long categoryId);
}
