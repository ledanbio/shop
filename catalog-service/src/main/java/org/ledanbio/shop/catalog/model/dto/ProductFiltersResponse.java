package org.ledanbio.shop.catalog.model.dto;

import java.util.List;

public record ProductFiltersResponse(List<FilterOptionResponse> categories,
                                     List<FilterOptionResponse> brands,
                                     PriceRangeResponse price,
                                     List<AttributeFilterResponse> attributes) {}
