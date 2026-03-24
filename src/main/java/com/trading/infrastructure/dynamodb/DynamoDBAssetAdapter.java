package com.trading.infrastructure.dynamodb;

import com.trading.domain.Asset;
import com.trading.domain.AssetPort;
import com.trading.domain.AssetWritePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class DynamoDBAssetAdapter implements AssetPort, AssetWritePort {

    private static final Logger log = LoggerFactory.getLogger(DynamoDBAssetAdapter.class);
    private static final int BATCH_MAX = 25;

    private final DynamoDbClient dynamoDbClient;

    public DynamoDBAssetAdapter(DynamoDbClient dynamoDbClient) {
        this.dynamoDbClient = dynamoDbClient;
    }

    @Override
    public List<Asset> getAvailableAssets() {
        List<Asset> result = new ArrayList<>();
        Map<String, AttributeValue> exclusiveStartKey = null;
        do {
            ScanRequest.Builder builder = ScanRequest.builder()
                    .tableName(DynamoDBTables.ASSETS);
            if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
                builder.exclusiveStartKey(exclusiveStartKey);
            }
            ScanResponse response = dynamoDbClient.scan(builder.build());
            for (Map<String, AttributeValue> item : response.items()) {
                result.add(toAsset(item));
            }
            exclusiveStartKey = response.lastEvaluatedKey();
        } while (exclusiveStartKey != null && !exclusiveStartKey.isEmpty());
        return List.copyOf(result);
    }

    @Override
    public void updatePrices(List<Asset> assets) {
        List<WriteRequest> writes = new ArrayList<>();
        for (Asset asset : assets) {
            Map<String, AttributeValue> item = Map.of(
                    DynamoDBTables.Assets.SYMBOL, AttributeValue.builder().s(asset.symbol()).build(),
                    DynamoDBTables.Assets.NAME, AttributeValue.builder().s(asset.name()).build(),
                    DynamoDBTables.Assets.PRICE, AttributeValue.builder().n(asset.price().toString()).build()
            );
            writes.add(WriteRequest.builder()
                    .putRequest(PutRequest.builder().item(item).build())
                    .build());
        }
        for (int i = 0; i < writes.size(); i += BATCH_MAX) {
            batchWriteWithRetry(writes.subList(i, Math.min(i + BATCH_MAX, writes.size())));
        }
    }

    private void batchWriteWithRetry(List<WriteRequest> chunk) {
        Map<String, List<WriteRequest>> requestItems = Map.of(DynamoDBTables.ASSETS, new ArrayList<>(chunk));
        BatchWriteItemResponse response = dynamoDbClient.batchWriteItem(
                BatchWriteItemRequest.builder().requestItems(requestItems).build());
        Map<String, List<WriteRequest>> unprocessed = response.unprocessedItems();
        int attempt = 0;
        while (unprocessed != null && !unprocessed.isEmpty() && attempt < 10) {
            sleep(50L * (1L << attempt)); // exponential backoff: 50ms, 100ms, 200ms, …
            response = dynamoDbClient.batchWriteItem(
                    BatchWriteItemRequest.builder().requestItems(new HashMap<>(unprocessed)).build());
            unprocessed = response.unprocessedItems();
            attempt++;
        }
        if (unprocessed != null && !unprocessed.isEmpty()) {
            log.warn("Unprocessed batch write items remain after {} retries: {}", attempt, unprocessed.size());
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private Asset toAsset(Map<String, AttributeValue> item) {
        String symbol = item.get(DynamoDBTables.Assets.SYMBOL).s();
        String name = item.get(DynamoDBTables.Assets.NAME).s();
        BigDecimal price = new BigDecimal(item.get(DynamoDBTables.Assets.PRICE).n());
        return new Asset(symbol, name, price);
    }
}
