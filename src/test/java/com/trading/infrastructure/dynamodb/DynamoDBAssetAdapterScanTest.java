package com.trading.infrastructure.dynamodb;

import com.trading.domain.Asset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DynamoDBAssetAdapterScanTest {

    @Mock
    private DynamoDbClient dynamoDbClient;

    @InjectMocks
    private DynamoDBAssetAdapter adapter;

    @Test
    void getAvailableAssets_followsPagination() {
        Map<String, AttributeValue> lek = Map.of("symbol", s("X"));
        ScanResponse page1 = ScanResponse.builder()
                .items(List.of(assetRow("AAPL", "Apple", "100")))
                .lastEvaluatedKey(lek)
                .build();
        ScanResponse page2 = ScanResponse.builder()
                .items(List.of(assetRow("MSFT", "Ms", "200")))
                .build();

        when(dynamoDbClient.scan(any(ScanRequest.class)))
                .thenReturn(page1)
                .thenReturn(page2);

        List<Asset> assets = adapter.getAvailableAssets();

        assertThat(assets).hasSize(2);
        assertThat(assets.get(0).symbol()).isEqualTo("AAPL");
        assertThat(assets.get(1).symbol()).isEqualTo("MSFT");
        verify(dynamoDbClient, times(2)).scan(any(ScanRequest.class));
    }

    private static Map<String, AttributeValue> assetRow(String sym, String name, String price) {
        return Map.of(
                DynamoDBTables.Assets.SYMBOL, s(sym),
                DynamoDBTables.Assets.NAME, s(name),
                DynamoDBTables.Assets.PRICE, n(price)
        );
    }

    private static AttributeValue s(String v) {
        return AttributeValue.builder().s(v).build();
    }

    private static AttributeValue n(String v) {
        return AttributeValue.builder().n(v).build();
    }
}
