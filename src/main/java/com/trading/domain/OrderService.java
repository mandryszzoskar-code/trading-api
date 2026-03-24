package com.trading.domain;

public interface OrderService {
    OrderResult placeOrder(PlaceOrderCommand command);
}
