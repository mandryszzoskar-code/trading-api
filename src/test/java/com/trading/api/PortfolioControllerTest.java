package com.trading.api;

import com.trading.domain.Portfolio;
import com.trading.domain.PortfolioPort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PortfolioController.class)
class PortfolioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PortfolioPort portfolioPort;

    @Test
    void getPortfolio_returnsAggregatedPositions() throws Exception {
        when(portfolioPort.getUserPortfolio("user-123")).thenReturn(List.of(
                new Portfolio("AAPL", 10, new BigDecimal("185.50")),
                new Portfolio("MSFT", 2, new BigDecimal("402.33"))
        ));

        mockMvc.perform(get("/portfolio/user-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].symbol").value("AAPL"))
                .andExpect(jsonPath("$[0].totalQuantity").value(10))
                .andExpect(jsonPath("$[0].averagePrice").value(185.50))
                .andExpect(jsonPath("$[1].symbol").value("MSFT"));
    }

    @Test
    void getPortfolio_empty_returnsEmptyList() throws Exception {
        when(portfolioPort.getUserPortfolio("user-456")).thenReturn(List.of());

        mockMvc.perform(get("/portfolio/user-456"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }
}
