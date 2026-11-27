package com.trustlens.asset.event;

public record AssetCreatedEvent(
        String assetId,
        String versionId,
        String ownerId,
        String filename,
        String sha256Hash,
        String mimeType,
        long fileSize
) {}
