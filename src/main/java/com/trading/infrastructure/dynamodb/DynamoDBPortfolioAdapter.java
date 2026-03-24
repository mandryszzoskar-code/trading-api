package com.trading.infrastructure.dynamodb;

import com.trading.domain.OrderStatus;
import com.trading.domain.Portfolio;
import com.trading.domain.PortfolioPort;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class DynamoDBPortfolioAdapter implements PortfolioPort {

    private final DynamoDbClient dynamoDbClient;

    public DynamoDBPortfolioAdapter(DynamoDbClient dynamoDbClient) {
        this.dynamoDbClient = dynamoDbClient;
    }

    @Override
    public List<Portfolio> getUserPortfolio(String userId) {
        Map<String, AttributeValue> expressionValues = Map.of(
                ":userId", AttributeValue.builder().s(userId).build(),
                ":status", AttributeValue.builder().s(OrderStatus.COMPLETED.value()).build()
        );

        List<Map<String, AttributeValue>> allItems = new ArrayList<>();
        Map<String, AttributeValue> exclusiveStartKey = null;
        do {
            QueryRequest.Builder builder = QueryRequest.builder()
                    .tableName(DynamoDBTables.ORDER_ITEMS)
                    .keyConditionExpression(DynamoDBTables.OrderItems.USER_ID + " = :userId")
                    .filterExpression("#status = :status")
                    .projectionExpression(DynamoDBTables.OrderItems.SYMBOL + ", "
                            + DynamoDBTables.OrderItems.QUANTITY + ", "
                            + DynamoDBTables.OrderItems.PRICE)
                    .expressionAttributeNames(Map.of("#status", DynamoDBTables.OrderItems.STATUS))
                    .expressionAttributeValues(expressionValues);
            if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
                builder.exclusiveStartKey(exclusiveStartKey);
            }
            QueryResponse response = dynamoDbClient.query(builder.build());
            allItems.addAll(response.items());
            exclusiveStartKey = response.lastEvaluatedKey();
        } while (exclusiveStartKey != null && !exclusiveStartKey.isEmpty());

        return aggregateBySymbol(allItems);
    }

    private List<Portfolio> aggregateBySymbol(List<Map<String, AttributeValue>> items) {
        return items.stream()
                .map(this::toOrderItemData)
                .collect(Collectors.groupingBy(OrderItemData::symbol))
                .entrySet().stream()
                .map(entry -> aggregateToPortfolio(entry.getKey(), entry.getValue()))
                .toList();
    }

    private Portfolio aggregateToPortfolio(String symbol, List<OrderItemData> symbolItems) {
        int totalQuantity = symbolItems.stream().mapToInt(OrderItemData::quantity).sum();
        BigDecimal weightedSum = symbolItems.stream()
                .map(i -> i.price().multiply(BigDecimal.valueOf(i.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal averagePrice = totalQuantity > 0
                ? weightedSum.divide(BigDecimal.valueOf(totalQuantity), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        return new Portfolio(symbol, totalQuantity, averagePrice);
    }

    private OrderItemData toOrderItemData(Map<String, AttributeValue> item) {
        String symbol = item.get(DynamoDBTables.OrderItems.SYMBOL).s();
        int quantity = Integer.parseInt(item.get(DynamoDBTables.OrderItems.QUANTITY).n());
        BigDecimal price = new BigDecimal(item.get(DynamoDBTables.OrderItems.PRICE).n());
        return new OrderItemData(symbol, quantity, price);
    }

    private record OrderItemData(String symbol, int quantity, BigDecimal price) {
    }
}
