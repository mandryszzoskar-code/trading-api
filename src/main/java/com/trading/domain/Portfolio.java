package com.trading.domain;

import java.math.BigDecimal;

public record Portfolio(String symbol, int totalQuantity, BigDecimal averagePrice) {
}
