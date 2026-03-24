package com.trading.infrastructure.dynamodb;

import com.trading.config.DynamoDBConfig;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class ApplicationStartupInitializer implements ApplicationRunner {

    private final DynamoDBConfig.TableInitializer tableInitializer;
    private final AssetSeeder assetSeeder;

    public ApplicationStartupInitializer(DynamoDBConfig.TableInitializer tableInitializer,
                                         AssetSeeder assetSeeder) {
        this.tableInitializer = tableInitializer;
        this.assetSeeder = assetSeeder;
    }

    @Override
    public void run(ApplicationArguments args) {
        tableInitializer.createTablesIfNotExist();
        assetSeeder.seedIfEmpty();
    }
}
