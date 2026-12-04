package org.ledanbio.shop.catalog.repository;

import org.ledanbio.shop.catalog.model.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    /**
     * Возвращает все категории, отсортированные по дате создания (новые первыми).
     */
    List<Category> findAllByOrderByCreatedAtDesc();
    
    
}