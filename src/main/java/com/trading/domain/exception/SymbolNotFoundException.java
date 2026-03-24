package com.trading.domain.exception;

public class SymbolNotFoundException extends RuntimeException {
    public SymbolNotFoundException(String symbol) {
        super("Asset not found: " + symbol);
    }
}
