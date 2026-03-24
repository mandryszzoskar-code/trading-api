package com.trading.domain;

import java.util.List;

public interface AssetWritePort {
    void updatePrices(List<Asset> assets);
}
