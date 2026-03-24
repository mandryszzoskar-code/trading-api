package com.trading.domain;

public enum OrderStatus {
    ACCEPTED,
    COMPLETED,
    REJECTED;

    public String value() {
        return name();
    }
}
