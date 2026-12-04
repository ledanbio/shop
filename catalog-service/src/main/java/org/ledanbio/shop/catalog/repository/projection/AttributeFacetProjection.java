package org.ledanbio.shop.catalog.repository.projection;

public interface AttributeFacetProjection {
    String getKey();
    String getValue();
    long getCount();
}