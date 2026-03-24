package com.trading.api.dto;

import java.math.BigDecimal;

public record PortfolioResponse(String symbol, int totalQuantity, BigDecimal averagePrice) {
}
