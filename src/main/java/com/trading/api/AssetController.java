package com.trading.api;

import com.trading.api.dto.AssetResponse;
import com.trading.domain.Asset;
import com.trading.domain.AssetPort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping
public class AssetController {

    private final AssetPort assetPort;

    public AssetController(AssetPort assetPort) {
        this.assetPort = assetPort;
    }

    @GetMapping("/assets")
    public ResponseEntity<List<AssetResponse>> getAssets() {
        List<Asset> assets = assetPort.getAvailableAssets();
        List<AssetResponse> response = assets.stream()
                .map(a -> new AssetResponse(a.symbol(), a.name(), a.price()))
                .toList();
        return ResponseEntity.ok(response);
    }
}
