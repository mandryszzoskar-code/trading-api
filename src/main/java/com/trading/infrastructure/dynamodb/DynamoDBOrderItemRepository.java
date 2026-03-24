package com.trading.infrastructure.dynamodb;

import com.trading.application.OrderItemRecord;
import com.trading.application.OrderItemRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.util.List;
import java.util.Map;

@Repository
public class DynamoDBOrderItemRepository implements OrderItemRepository {

    private static final Logger log = LoggerFactory.getLogger(DynamoDBOrderItemRepository.class);

    private final DynamoDbClient dynamoDbClient;

    public DynamoDBOrderItemRepository(DynamoDbClient dynamoDbClient) {
        this.dynamoDbClient = dynamoDbClient;
    }

    @Override
    public void saveOrderItems(String orderId, String userId, List<OrderItemRecord> items) {
        List<TransactWriteItem> writeItems = items.stream()
                .map(item -> buildPutItem(orderId, userId, item))
                .toList();

        dynamoDbClient.transactWriteItems(TransactWriteItemsRequest.builder()
                .transactItems(writeItems)
                .build());

        log.debug("Persisted {} order items for orderId={}", items.size(), orderId);
    }

    private TransactWriteItem buildPutItem(String orderId, String userId, OrderItemRecord item) {
        String orderIdSymbol = orderId + "#" + item.symbol();
        Map<String, AttributeValue> itemMap = Map.of(
                DynamoDBTables.OrderItems.USER_ID, AttributeValue.builder().s(userId).build(),
                DynamoDBTables.OrderItems.ORDER_ID_SYMBOL, AttributeValue.builder().s(orderIdSymbol).build(),
                DynamoDBTables.OrderItems.ORDER_ID, AttributeValue.builder().s(orderId).build(),
                DynamoDBTables.OrderItems.SYMBOL, AttributeValue.builder().s(item.symbol()).build(),
                DynamoDBTables.OrderItems.QUANTITY, AttributeValue.builder().n(String.valueOf(item.quantity())).build(),
                DynamoDBTables.OrderItems.PRICE, AttributeValue.builder().n(item.price().toString()).build(),
                DynamoDBTables.OrderItems.STATUS, AttributeValue.builder().s(item.status()).build()
        );

        return TransactWriteItem.builder()
                .put(Put.builder()
                        .tableName(DynamoDBTables.ORDER_ITEMS)
                        .item(itemMap)
                        .build())
                .build();
    }
}
