package com.trustlens.asset.event;

public record AssetVersionCreatedEvent(
        String assetId,
        String versionId,
        String parentVersionId,
        int versionNumber,
        String userId,
        String sha256Hash,
        String changeSummary
) {}
