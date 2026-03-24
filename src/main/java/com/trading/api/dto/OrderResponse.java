package com.trading.api.dto;

public record OrderResponse(String orderId, String status, int itemsReceived) {
}
