package org.ledanbio.shop.model.dto;

import java.math.BigDecimal;

public record PriceRangeResponse(BigDecimal min, BigDecimal max) {}
