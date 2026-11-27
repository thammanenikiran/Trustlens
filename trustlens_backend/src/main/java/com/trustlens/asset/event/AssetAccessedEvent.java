package com.trustlens.asset.event;

public record AssetAccessedEvent(
        String assetId,
        String userId,
        String action,
        String ipAddress
) {}
