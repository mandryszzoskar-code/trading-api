package com.trading.config;

import com.trading.infrastructure.dynamodb.DynamoDBTables;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.net.URI;

@Configuration
public class DynamoDBConfig {

    @Value("${amazon.dynamodb.endpoint:}")
    private String dynamoDbEndpoint;

    @Value("${aws.access-key-id:local}")
    private String accessKeyId;

    @Value("${aws.secret-access-key:local}")
    private String secretAccessKey;

    @Value("${amazon.dynamodb.region:us-east-1}")
    private String region;

    @Bean
    public DynamoDbClient dynamoDbClient() {
        var builder = DynamoDbClient.builder()
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKeyId, secretAccessKey)));

        if (dynamoDbEndpoint != null && !dynamoDbEndpoint.isBlank()) {
            builder.endpointOverride(URI.create(dynamoDbEndpoint));
        }

        return builder.build();
    }

    @Bean
    public TableInitializer tableInitializer(DynamoDbClient dynamoDbClient) {
        return new TableInitializer(dynamoDbClient);
    }

    public static class TableInitializer {

        private final DynamoDbClient client;

        public TableInitializer(DynamoDbClient client) {
            this.client = client;
        }

        public void createTablesIfNotExist() {
            createAssetsTableIfNotExists();
            createOrderItemsTableIfNotExists();
        }

        private void createAssetsTableIfNotExists() {
            try {
                client.describeTable(DescribeTableRequest.builder().tableName(DynamoDBTables.ASSETS).build());
            } catch (ResourceNotFoundException e) {
                client.createTable(CreateTableRequest.builder()
                        .tableName(DynamoDBTables.ASSETS)
                        .keySchema(KeySchemaElement.builder()
                                .attributeName(DynamoDBTables.Assets.SYMBOL)
                                .keyType(KeyType.HASH)
                                .build())
                        .attributeDefinitions(AttributeDefinition.builder()
                                .attributeName(DynamoDBTables.Assets.SYMBOL)
                                .attributeType(ScalarAttributeType.S)
                                .build())
                        .billingMode(BillingMode.PAY_PER_REQUEST)
                        .build());
            }
        }

        private void createOrderItemsTableIfNotExists() {
            try {
                client.describeTable(DescribeTableRequest.builder().tableName(DynamoDBTables.ORDER_ITEMS).build());
            } catch (ResourceNotFoundException e) {
                client.createTable(CreateTableRequest.builder()
                        .tableName(DynamoDBTables.ORDER_ITEMS)
                        .keySchema(
                                KeySchemaElement.builder()
                                        .attributeName(DynamoDBTables.OrderItems.USER_ID)
                                        .keyType(KeyType.HASH)
                                        .build(),
                                KeySchemaElement.builder()
                                        .attributeName(DynamoDBTables.OrderItems.ORDER_ID_SYMBOL)
                                        .keyType(KeyType.RANGE)
                                        .build()
                        )
                        .attributeDefinitions(
                                AttributeDefinition.builder()
                                        .attributeName(DynamoDBTables.OrderItems.USER_ID)
                                        .attributeType(ScalarAttributeType.S)
                                        .build(),
                                AttributeDefinition.builder()
                                        .attributeName(DynamoDBTables.OrderItems.ORDER_ID_SYMBOL)
                                        .attributeType(ScalarAttributeType.S)
                                        .build(),
                                AttributeDefinition.builder()
                                        .attributeName(DynamoDBTables.OrderItems.ORDER_ID)
                                        .attributeType(ScalarAttributeType.S)
                                        .build(),
                                AttributeDefinition.builder()
                                        .attributeName(DynamoDBTables.OrderItems.SYMBOL)
                                        .attributeType(ScalarAttributeType.S)
                                        .build()
                        )
                        .globalSecondaryIndexes(GlobalSecondaryIndex.builder()
                                .indexName(DynamoDBTables.OrderItems.ORDER_ID_INDEX)
                                .keySchema(
                                        KeySchemaElement.builder()
                                                .attributeName(DynamoDBTables.OrderItems.ORDER_ID)
                                                .keyType(KeyType.HASH)
                                                .build(),
                                        KeySchemaElement.builder()
                                                .attributeName(DynamoDBTables.OrderItems.SYMBOL)
                                                .keyType(KeyType.RANGE)
                                                .build()
                                )
                                .projection(Projection.builder().projectionType(ProjectionType.ALL).build())
                                .build())
                        .billingMode(BillingMode.PAY_PER_REQUEST)
                        .build());
            }
        }
    }
}
