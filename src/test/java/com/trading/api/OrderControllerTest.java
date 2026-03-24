package com.trading.api;

import com.trading.domain.OrderResult;
import com.trading.domain.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OrderService orderService;

    @Test
    void placeOrder_validRequest_returnsAccepted() throws Exception {
        when(orderService.placeOrder(any())).thenReturn(new OrderResult("order-uuid-123", "ACCEPTED", 2));

        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "userId": "user-123",
                                    "assets": [
                                        {"symbol": "AAPL", "quantity": 5},
                                        {"symbol": "MSFT", "quantity": 2}
                                    ]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value("order-uuid-123"))
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.itemsReceived").value(2));
    }

    @Test
    void placeOrder_invalidQuantity_returns400() throws Exception {
        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "userId": "user-123",
                                    "assets": [
                                        {"symbol": "AAPL", "quantity": 0}
                                    ]
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void placeOrder_missingUserId_returns400() throws Exception {
        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "userId": "",
                                    "assets": [
                                        {"symbol": "AAPL", "quantity": 5}
                                    ]
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
}
