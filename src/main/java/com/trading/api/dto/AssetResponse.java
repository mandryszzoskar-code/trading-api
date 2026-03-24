package com.trading.api.dto;

import java.math.BigDecimal;

public record AssetResponse(String symbol, String name, BigDecimal price) {
}
