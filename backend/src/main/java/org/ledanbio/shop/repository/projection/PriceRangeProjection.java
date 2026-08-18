package org.ledanbio.shop.repository.projection;

import java.math.BigDecimal;

public interface PriceRangeProjection {
    BigDecimal getMin();
    BigDecimal getMax();
}
