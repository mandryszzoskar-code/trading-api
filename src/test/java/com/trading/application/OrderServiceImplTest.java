package com.trading.application;

import com.trading.domain.*;
import com.trading.domain.exception.SymbolNotFoundException;
import com.trading.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private AssetPort assetPort;

    @Mock
    private OrderItemRepository orderItemRepository;

    private OrderServiceImpl orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderServiceImpl(assetPort, orderItemRepository);
    }

    @Test
    void placeOrder_success_singleCatalogRead_noPerSymbolGet() {
        List<Asset> catalog = List.of(
                new Asset("AAPL", "Apple Inc.", new BigDecimal("189.12")),
                new Asset("MSFT", "Microsoft", new BigDecimal("402.33"))
        );
        when(assetPort.getAvailableAssets()).thenReturn(catalog);

        PlaceOrderCommand command = new PlaceOrderCommand("user-123", List.of(
                new OrderItemRequest("AAPL", 5),
                new OrderItemRequest("MSFT", 2)
        ));

        OrderResult result = orderService.placeOrder(command);

        assertThat(result.orderId()).isNotNull();
        assertThat(result.status()).isEqualTo("ACCEPTED");
        assertThat(result.itemsReceived()).isEqualTo(2);

        verify(assetPort, times(1)).getAvailableAssets();

        ArgumentCaptor<List<OrderItemRecord>> itemsCaptor = ArgumentCaptor.forClass(List.class);
        verify(orderItemRepository).saveOrderItems(anyString(), eq("user-123"), itemsCaptor.capture());
        List<OrderItemRecord> savedItems = itemsCaptor.getValue();
        assertThat(savedItems).hasSize(2);
        assertThat(savedItems.get(0).symbol()).isEqualTo("AAPL");
        assertThat(savedItems.get(0).quantity()).isEqualTo(5);
        assertThat(savedItems.get(0).price()).isEqualByComparingTo(new BigDecimal("189.12"));
        assertThat(savedItems.get(0).status()).isEqualTo("ACCEPTED");
    }

    @Test
    void placeOrder_duplicateSymbol_throwsValidationException() {
        when(assetPort.getAvailableAssets()).thenReturn(List.of(
                new Asset("AAPL", "Apple Inc.", new BigDecimal("189.12"))
        ));

        PlaceOrderCommand command = new PlaceOrderCommand("user-123", List.of(
                new OrderItemRequest("AAPL", 5),
                new OrderItemRequest("AAPL", 2)
        ));

        assertThatThrownBy(() -> orderService.placeOrder(command))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Duplicate symbol");

        verify(orderItemRepository, never()).saveOrderItems(anyString(), anyString(), anyList());
    }

    @Test
    void placeOrder_quantityZero_throwsValidationException() {
        when(assetPort.getAvailableAssets()).thenReturn(List.of());

        PlaceOrderCommand command = new PlaceOrderCommand("user-123", List.of(
                new OrderItemRequest("AAPL", 0)
        ));

        assertThatThrownBy(() -> orderService.placeOrder(command))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Quantity must be greater than 0");

        verify(orderItemRepository, never()).saveOrderItems(anyString(), anyString(), anyList());
    }

    @Test
    void placeOrder_symbolNotFound_throwsSymbolNotFoundException() {
        when(assetPort.getAvailableAssets()).thenReturn(List.of());

        PlaceOrderCommand command = new PlaceOrderCommand("user-123", List.of(
                new OrderItemRequest("INVALID", 5)
        ));

        assertThatThrownBy(() -> orderService.placeOrder(command))
                .isInstanceOf(SymbolNotFoundException.class)
                .hasMessageContaining("INVALID");

        verify(orderItemRepository, never()).saveOrderItems(anyString(), anyString(), anyList());
    }

    @Test
    void placeOrder_emptyAssets_throwsValidationException() {
        when(assetPort.getAvailableAssets()).thenReturn(List.of());

        PlaceOrderCommand command = new PlaceOrderCommand("user-123", List.of());

        assertThatThrownBy(() -> orderService.placeOrder(command))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("at least one asset");

        verify(orderItemRepository, never()).saveOrderItems(anyString(), anyString(), anyList());
    }

    @Test
    void placeOrder_repositoryFailure_propagates() {
        when(assetPort.getAvailableAssets()).thenReturn(List.of(
                new Asset("AAPL", "Apple Inc.", new BigDecimal("189.12"))
        ));
        doThrow(new RuntimeException("DynamoDB unavailable")).when(orderItemRepository)
                .saveOrderItems(anyString(), anyString(), anyList());

        PlaceOrderCommand command = new PlaceOrderCommand("user-123", List.of(
                new OrderItemRequest("AAPL", 1)
        ));

        assertThatThrownBy(() -> orderService.placeOrder(command))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("DynamoDB unavailable");
    }
}
