package org.ledanbio.shop.catalog.service;

import org.junit.jupiter.api.Test;
import org.ledanbio.shop.catalog.model.entity.Product;
import org.ledanbio.shop.catalog.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test for the asynchronous rating projection (plan step 8): catalog
 * applies the derived aggregate shipped by review-service, never touching the
 * reviews table.
 */
class RatingUpdateServiceTest {

    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final RatingUpdateService ratingUpdateService = new RatingUpdateService(productRepository);

    @Test
    void appliesDerivedAggregateToProduct() {
        Product product = Product.builder().id(1L).name("P1").build();
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        ratingUpdateService.applyRating(1L, 4.3333, 3);

        assertEquals(0, new BigDecimal("4.33").compareTo(product.getRatingAverage()));
        assertEquals(3, product.getReviewsCount());
        assertEquals(BigDecimal.valueOf(4.33), product.getRatingAverage());
        verify(productRepository).findById(1L);
    }

    @Test
    void ignoresUnknownProduct() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        ratingUpdateService.applyRating(99L, 5.0, 1);

        verify(productRepository).findById(99L);
        verify(productRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }
}