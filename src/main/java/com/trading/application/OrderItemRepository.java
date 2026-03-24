package com.trading.application;

import java.util.List;

public interface OrderItemRepository {
    void saveOrderItems(String orderId, String userId, List<OrderItemRecord> items);
}
