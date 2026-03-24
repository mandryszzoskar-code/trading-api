package com.trading.api;

import com.trading.api.dto.PortfolioResponse;
import com.trading.domain.Portfolio;
import com.trading.domain.PortfolioPort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping
public class PortfolioController {

    private final PortfolioPort portfolioPort;

    public PortfolioController(PortfolioPort portfolioPort) {
        this.portfolioPort = portfolioPort;
    }

    @GetMapping("/portfolio/{userId}")
    public ResponseEntity<List<PortfolioResponse>> getPortfolio(@PathVariable String userId) {
        List<Portfolio> portfolio = portfolioPort.getUserPortfolio(userId);
        List<PortfolioResponse> response = portfolio.stream()
                .map(p -> new PortfolioResponse(p.symbol(), p.totalQuantity(), p.averagePrice()))
                .toList();
        return ResponseEntity.ok(response);
    }
}
