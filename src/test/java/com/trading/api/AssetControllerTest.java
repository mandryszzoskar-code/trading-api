package com.trading.api;

import com.trading.domain.Asset;
import com.trading.domain.AssetPort;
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

@WebMvcTest(AssetController.class)
class AssetControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AssetPort assetPort;

    @Test
    void getAssets_returnsList() throws Exception {
        when(assetPort.getAvailableAssets()).thenReturn(List.of(
                new Asset("AAPL", "Apple Inc.", new BigDecimal("189.12")),
                new Asset("MSFT", "Microsoft", new BigDecimal("402.33"))
        ));

        mockMvc.perform(get("/assets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].symbol").value("AAPL"))
                .andExpect(jsonPath("$[0].name").value("Apple Inc."))
                .andExpect(jsonPath("$[0].price").value(189.12))
                .andExpect(jsonPath("$[1].symbol").value("MSFT"));
    }
}
