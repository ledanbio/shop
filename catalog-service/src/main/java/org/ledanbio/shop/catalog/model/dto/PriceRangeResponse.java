package org.ledanbio.shop.catalog.model.dto;

import java.math.BigDecimal;

public record PriceRangeResponse(BigDecimal min, BigDecimal max) {}
