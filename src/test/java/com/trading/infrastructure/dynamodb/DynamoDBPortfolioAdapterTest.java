package com.trading.infrastructure.dynamodb;

import com.trading.domain.Portfolio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DynamoDBPortfolioAdapterTest {

    @Mock
    private DynamoDbClient dynamoDbClient;

    @InjectMocks
    private DynamoDBPortfolioAdapter adapter;

    @Test
    void aggregatesWeightedAverageAcrossPages() {
        Map<String, AttributeValue> key1 = Map.of("userId", s("u1"));
        QueryResponse page1 = QueryResponse.builder()
                .items(List.of(orderItem("AAPL", 5, "100.00")))
                .lastEvaluatedKey(key1)
                .build();
        QueryResponse page2 = QueryResponse.builder()
                .items(List.of(orderItem("AAPL", 10, "200.00")))
                .build();

        when(dynamoDbClient.query(any(QueryRequest.class)))
                .thenReturn(page1)
                .thenReturn(page2);

        List<Portfolio> result = adapter.getUserPortfolio("u1");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).symbol()).isEqualTo("AAPL");
        assertThat(result.get(0).totalQuantity()).isEqualTo(15);
        assertThat(result.get(0).averagePrice()).isEqualByComparingTo(new BigDecimal("166.67"));

        verify(dynamoDbClient, times(2)).query(any(QueryRequest.class));
    }

    private static Map<String, AttributeValue> orderItem(String symbol, int qty, String price) {
        return Map.of(
                DynamoDBTables.OrderItems.SYMBOL, s(symbol),
                DynamoDBTables.OrderItems.QUANTITY, n(String.valueOf(qty)),
                DynamoDBTables.OrderItems.PRICE, n(price)
        );
    }

    private static AttributeValue s(String v) {
        return AttributeValue.builder().s(v).build();
    }

    private static AttributeValue n(String v) {
        return AttributeValue.builder().n(v).build();
    }
}
