package org.ledanbio.shop.catalog.repository.projection;

import java.math.BigDecimal;

public interface PriceRangeProjection {
    BigDecimal getMin();
    BigDecimal getMax();
}
