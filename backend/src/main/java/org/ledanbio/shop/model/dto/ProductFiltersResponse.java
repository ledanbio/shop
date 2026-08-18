package org.ledanbio.shop.model.dto;

import java.util.List;

public record ProductFiltersResponse(List<FilterOptionResponse> categories,
                                     List<FilterOptionResponse> brands,
                                     PriceRangeResponse price,
                                     List<AttributeFilterResponse> attributes) {}
