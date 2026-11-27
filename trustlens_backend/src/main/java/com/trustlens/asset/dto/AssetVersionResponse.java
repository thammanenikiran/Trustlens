package com.trustlens.asset.dto;

import com.trustlens.asset.entity.AssetVersion;

import java.time.Instant;

public record AssetVersionResponse(
        String id,
        String assetId,
        int versionNumber,
        String parentVersionId,
        String originalFilename,
        long fileSize,
        String sha256Hash,
        String mimeType,
        String changeSummary,
        String createdBy,
        Instant createdAt
) {
    public static AssetVersionResponse from(AssetVersion version) {
        return new AssetVersionResponse(
                version.getId(),
                version.getAsset().getId(),
                version.getVersionNumber(),
                version.getParentVersionId(),
                version.getOriginalFilename(),
                version.getFileSize(),
                version.getSha256Hash(),
                version.getMimeType(),
                version.getChangeSummary(),
                version.getCreatedBy(),
                version.getCreatedAt()
        );
    }
}
