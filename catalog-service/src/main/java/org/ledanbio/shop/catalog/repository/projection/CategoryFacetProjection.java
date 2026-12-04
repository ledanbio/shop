package org.ledanbio.shop.catalog.repository.projection;

public interface CategoryFacetProjection {
    String getId();
    String getName();
    long getCount();
}