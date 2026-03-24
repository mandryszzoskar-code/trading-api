package com.trading.api;

import com.trading.domain.exception.SymbolNotFoundException;
import com.trading.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(OrderController.class)
@Import(GlobalExceptionHandler.class)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private com.trading.domain.OrderService orderService;

    @Test
    void symbolNotFound_returns404() throws Exception {
        when(orderService.placeOrder(any())).thenThrow(new SymbolNotFoundException("INVALID"));

        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "userId": "user-123",
                                    "assets": [{"symbol": "INVALID", "quantity": 5}]
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Asset not found: INVALID"));
    }

    @Test
    void validationException_returns400() throws Exception {
        when(orderService.placeOrder(any())).thenThrow(new ValidationException("Duplicate symbol in order: AAPL"));

        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "userId": "user-123",
                                    "assets": [
                                        {"symbol": "AAPL", "quantity": 5},
                                        {"symbol": "AAPL", "quantity": 2}
                                    ]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Duplicate symbol in order: AAPL"));
    }

    @Test
    void unexpectedException_returns500() throws Exception {
        when(orderService.placeOrder(any())).thenThrow(new RuntimeException("boom"));

        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "userId": "user-123",
                                    "assets": [{"symbol": "AAPL", "quantity": 5}]
                                }
                                """))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"));
    }
}
