package com.trading.domain;

public record OrderResult(String orderId, String status, int itemsReceived) {
}
