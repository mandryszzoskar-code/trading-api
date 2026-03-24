package com.trading.domain;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PlaceOrderCommand(
        @NotBlank(message = "UserId is required")
        String userId,
        @NotEmpty(message = "At least one asset is required")
        @Size(min = 1, max = 300, message = "Order must contain 1 to 300 different assets")
        @Valid
        List<OrderItemRequest> assets
) {
}
