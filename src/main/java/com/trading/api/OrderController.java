package com.trading.api;

import com.trading.api.dto.OrderRequest;
import com.trading.api.dto.OrderResponse;
import com.trading.domain.OrderItemRequest;
import com.trading.domain.OrderResult;
import com.trading.domain.OrderService;
import com.trading.domain.PlaceOrderCommand;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/orders")
    public ResponseEntity<OrderResponse> placeOrder(@Valid @RequestBody OrderRequest request) {
        PlaceOrderCommand command = toCommand(request);
        OrderResult result = orderService.placeOrder(command);
        return ResponseEntity.ok(toResponse(result));
    }

    private static PlaceOrderCommand toCommand(OrderRequest request) {
        List<OrderItemRequest> assets = request.assets().stream()
                .map(a -> new OrderItemRequest(a.symbol(), a.quantity()))
                .toList();
        return new PlaceOrderCommand(request.userId(), assets);
    }

    private static OrderResponse toResponse(OrderResult result) {
        return new OrderResponse(result.orderId(), result.status(), result.itemsReceived());
    }
}
