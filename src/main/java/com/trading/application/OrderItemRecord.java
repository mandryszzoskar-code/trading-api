package com.trading.application;

import java.math.BigDecimal;

public record OrderItemRecord(String symbol, int quantity, BigDecimal price, String status) {
}
