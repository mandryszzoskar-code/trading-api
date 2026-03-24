package com.trading.application;

import com.trading.domain.Asset;
import com.trading.domain.OrderItemRequest;
import com.trading.domain.exception.SymbolNotFoundException;
import com.trading.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderValidationTest {

    @Test
    void rejectsMoreThan100DistinctSymbols() {
        Map<String, Asset> catalog = Map.of("AAPL", new Asset("AAPL", "x", BigDecimal.ONE));
        List<OrderItemRequest> lines = IntStream.range(0, 101)
                .mapToObj(i -> new OrderItemRequest("S" + i, 1))
                .toList();

        assertThatThrownBy(() -> OrderValidation.validate(lines, catalog))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("100");
    }

    @Test
    void rejectsDuplicateSymbols() {
        Map<String, Asset> catalog = Map.of(
                "AAPL", new Asset("AAPL", "Apple", new BigDecimal("1")),
                "MSFT", new Asset("MSFT", "Ms", new BigDecimal("2"))
        );
        List<OrderItemRequest> lines = List.of(
                new OrderItemRequest("AAPL", 1),
                new OrderItemRequest("AAPL", 1)
        );

        assertThatThrownBy(() -> OrderValidation.validate(lines, catalog))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Duplicate");
    }

    @Test
    void rejectsMissingSymbolInCatalog() {
        Map<String, Asset> catalog = Map.of("AAPL", new Asset("AAPL", "Apple", BigDecimal.ONE));
        List<OrderItemRequest> lines = List.of(new OrderItemRequest("MSFT", 1));

        assertThatThrownBy(() -> OrderValidation.validate(lines, catalog))
                .isInstanceOf(SymbolNotFoundException.class);
    }

    @Test
    void accepts100DistinctSymbols() {
        Map<String, Asset> catalog = new LinkedHashMap<>();
        List<OrderItemRequest> lines = IntStream.range(0, 100)
                .mapToObj(i -> {
                    String sym = "S" + i;
                    catalog.put(sym, new Asset(sym, "n", BigDecimal.ONE));
                    return new OrderItemRequest(sym, 1);
                })
                .toList();

        OrderValidation.validate(lines, catalog);
    }
}
