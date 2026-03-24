package com.trading.infrastructure.dynamodb;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Component
public class AssetSeeder {

    private static final Logger log = LoggerFactory.getLogger(AssetSeeder.class);

    private static final List<AssetSeedData> INITIAL_ASSETS = List.of(
            new AssetSeedData("AAPL", "Apple Inc.", new BigDecimal("189.12")),
            new AssetSeedData("MSFT", "Microsoft", new BigDecimal("402.33")),
            new AssetSeedData("TSLA", "Tesla", new BigDecimal("215.40")),
            new AssetSeedData("GOOGL", "Alphabet Inc.", new BigDecimal("142.50")),
            new AssetSeedData("AMZN", "Amazon.com", new BigDecimal("178.25"))
    );

    private final DynamoDbClient dynamoDbClient;

    public AssetSeeder(DynamoDbClient dynamoDbClient) {
        this.dynamoDbClient = dynamoDbClient;
    }

    public void seedIfEmpty() {
        ScanResponse scan = dynamoDbClient.scan(ScanRequest.builder()
                .tableName(DynamoDBTables.ASSETS)
                .limit(1)
                .build());

        if (scan.items().isEmpty()) {
            log.info("Assets table is empty, seeding initial data");
            INITIAL_ASSETS.forEach(this::putAsset);
        }
    }

    private void putAsset(AssetSeedData seed) {
        BigDecimal price = applyPriceVariation(seed.basePrice());
        dynamoDbClient.putItem(PutItemRequest.builder()
                .tableName(DynamoDBTables.ASSETS)
                .item(Map.of(
                        DynamoDBTables.Assets.SYMBOL, AttributeValue.builder().s(seed.symbol()).build(),
                        DynamoDBTables.Assets.NAME, AttributeValue.builder().s(seed.name()).build(),
                        DynamoDBTables.Assets.PRICE, AttributeValue.builder().n(price.toString()).build()
                ))
                .build());
    }

    private static BigDecimal applyPriceVariation(BigDecimal basePrice) {
        double variation = java.util.concurrent.ThreadLocalRandom.current().nextDouble(0.95, 1.05);
        return basePrice.multiply(BigDecimal.valueOf(variation))
                .setScale(2, java.math.RoundingMode.HALF_UP);
    }

    private record AssetSeedData(String symbol, String name, BigDecimal basePrice) {
    }
}
