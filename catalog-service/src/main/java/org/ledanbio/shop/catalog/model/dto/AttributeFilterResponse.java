package org.ledanbio.shop.catalog.model.dto;

import java.util.List;

public record AttributeFilterResponse(String key, String label, String type, String unit,
                                     List<FilterOptionResponse> options, Double min, Double max) {}
