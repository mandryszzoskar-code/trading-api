package com.trading.infrastructure.dynamodb;

public final class DynamoDBTables {

    public static final String ASSETS = "assets";
    public static final String ORDER_ITEMS = "order_items";

    public static final class Assets {
        public static final String SYMBOL = "symbol";
        public static final String NAME = "name";
        public static final String PRICE = "price";
    }

    public static final class OrderItems {
        public static final String USER_ID = "userId";
        public static final String ORDER_ID_SYMBOL = "orderIdSymbol";
        public static final String ORDER_ID = "orderId";
        public static final String SYMBOL = "symbol";
        public static final String QUANTITY = "quantity";
        public static final String PRICE = "price";
        public static final String STATUS = "status";
        public static final String ORDER_ID_INDEX = "orderId-index";
    }

    private DynamoDBTables() {
    }
}
