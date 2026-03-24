package com.trading.application;

import com.trading.domain.Asset;
import com.trading.domain.OrderItemRequest;
import com.trading.domain.exception.SymbolNotFoundException;
import com.trading.domain.exception.ValidationException;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class OrderValidation {

    private static final int MAX_ASSETS = 100; // DynamoDB TransactWriteItems limit

    private OrderValidation() {
    }

    static void validate(List<OrderItemRequest> lines, Map<String, Asset> catalogSnapshot) {
        if (lines == null || lines.isEmpty()) {
            throw new ValidationException("Order must contain at least one asset");
        }
        if (lines.size() > MAX_ASSETS) {
            throw new ValidationException("Order cannot contain more than " + MAX_ASSETS + " different assets");
        }

        Set<String> seenSymbols = new HashSet<>();
        for (OrderItemRequest item : lines) {
            if (item.quantity() <= 0) {
                throw new ValidationException("Quantity must be greater than 0 for symbol: " + item.symbol());
            }
            if (!seenSymbols.add(item.symbol())) {
                throw new ValidationException("Duplicate symbol in order: " + item.symbol());
            }
            if (!catalogSnapshot.containsKey(item.symbol())) {
                throw new SymbolNotFoundException(item.symbol());
            }
        }
    }
}
