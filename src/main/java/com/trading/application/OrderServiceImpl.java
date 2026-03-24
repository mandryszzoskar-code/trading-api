package com.trading.application;

import com.trading.domain.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class OrderServiceImpl implements OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);

    private final AssetPort assetPort;
    private final OrderItemRepository orderItemRepository;

    public OrderServiceImpl(AssetPort assetPort, OrderItemRepository orderItemRepository) {
        this.assetPort = assetPort;
        this.orderItemRepository = orderItemRepository;
    }

    @Override
    public OrderResult placeOrder(PlaceOrderCommand command) {
        List<OrderItemRequest> lines = command.assets();

        Map<String, Asset> catalogSnapshot = assetPort.getAvailableAssets().stream()
                .collect(Collectors.toMap(Asset::symbol, Function.identity(), (a, b) -> a, LinkedHashMap::new));

        OrderValidation.validate(lines, catalogSnapshot);

        String orderId = UUID.randomUUID().toString();
        List<OrderItemRecord> itemsToSave = lines.stream()
                .map(line -> {
                    Asset asset = catalogSnapshot.get(line.symbol());
                    return new OrderItemRecord(
                            line.symbol(),
                            line.quantity(),
                            asset.price(),
                            OrderStatus.ACCEPTED.value()
                    );
                })
                .toList();

        orderItemRepository.saveOrderItems(orderId, command.userId(), itemsToSave);

        log.info("Order placed: orderId={}, userId={}, itemsCount={}", orderId, command.userId(), itemsToSave.size());

        return new OrderResult(orderId, OrderStatus.ACCEPTED.value(), itemsToSave.size());
    }
}
