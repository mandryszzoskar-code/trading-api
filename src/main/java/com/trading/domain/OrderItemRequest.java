package com.trading.domain;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record OrderItemRequest(
        @NotBlank(message = "Symbol is required")
        String symbol,
        @Min(value = 1, message = "Quantity must be greater than 0")
        int quantity
) {
}
