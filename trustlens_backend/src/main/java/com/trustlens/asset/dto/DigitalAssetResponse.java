package com.trustlens.asset.dto;

import com.trustlens.asset.entity.*;

import java.time.Instant;

public record DigitalAssetResponse(
        String id,
        String ownerId,
        String organizationId,
        String originalFilename,
        FileType fileType,
        String mimeType,
        long fileSize,
        String sha256Hash,
        AssetVisibility visibility,
        SecurityScanStatus securityScanStatus,
        int currentVersionNumber,
        AssetStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static DigitalAssetResponse from(DigitalAsset asset) {
        return new DigitalAssetResponse(
                asset.getId(),
                asset.getOwnerId(),
                asset.getOrganizationId(),
                asset.getOriginalFilename(),
                asset.getFileType(),
                asset.getMimeType(),
                asset.getFileSize(),
                asset.getSha256Hash(),
                asset.getVisibility(),
                asset.getSecurityScanStatus(),
                asset.getCurrentVersionNumber(),
                asset.getStatus(),
                asset.getCreatedAt(),
                asset.getUpdatedAt()
        );
    }
}
