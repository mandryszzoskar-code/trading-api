package com.trading.infrastructure.dynamodb;

import com.trading.domain.Asset;
import com.trading.domain.AssetPort;
import com.trading.domain.AssetWritePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Component
@ConditionalOnProperty(name = "trading.price-simulation.enabled", havingValue = "true", matchIfMissing = true)
public class PriceSimulationScheduler {

    private static final Logger log = LoggerFactory.getLogger(PriceSimulationScheduler.class);
    private static final double PRICE_VARIATION_MIN = 0.95;
    private static final double PRICE_VARIATION_MAX = 1.05;

    private final AssetPort assetPort;
    private final AssetWritePort assetWritePort;

    public PriceSimulationScheduler(AssetPort assetPort, AssetWritePort assetWritePort) {
        this.assetPort = assetPort;
        this.assetWritePort = assetWritePort;
    }

    @Scheduled(fixedDelayString = "${trading.price-simulation.interval-ms:60000}")
    public void simulatePriceChanges() {
        List<Asset> updated = assetPort.getAvailableAssets().stream()
                .map(a -> new Asset(a.symbol(), a.name(), applyVariation(a.price())))
                .toList();
        assetWritePort.updatePrices(updated);
        log.debug("Updated prices for {} assets", updated.size());
    }

    private static BigDecimal applyVariation(BigDecimal price) {
        double variation = ThreadLocalRandom.current().nextDouble(PRICE_VARIATION_MIN, PRICE_VARIATION_MAX);
        return price.multiply(BigDecimal.valueOf(variation))
                .setScale(2, RoundingMode.HALF_UP);
    }
}
