package com.trading.domain;

import java.math.BigDecimal;

public record Asset(String symbol, String name, BigDecimal price) {
}
