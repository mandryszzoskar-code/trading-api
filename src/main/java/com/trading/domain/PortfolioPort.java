package com.trading.domain;

import java.util.List;

public interface PortfolioPort {
    List<Portfolio> getUserPortfolio(String userId);
}
