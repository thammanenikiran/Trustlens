package com.trustlens.audit.listener;

import com.trustlens.asset.event.AssetAccessedEvent;
import com.trustlens.asset.event.AssetCreatedEvent;
import com.trustlens.asset.event.AssetVersionCreatedEvent;
import com.trustlens.audit.service.AuditService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class AuditEventListener {

    private final AuditService auditService;

    public AuditEventListener(AuditService auditService) {
        this.auditService = auditService;
    }

    @EventListener
    public void onAssetCreated(AssetCreatedEvent event) {
        auditService.logAction(
                event.ownerId(),
                "FILE_UPLOAD",
                "DIGITAL_ASSET",
                event.assetId(),
                "SUCCESS",
                String.format("{\"filename\":\"%s\",\"sha256\":\"%s\",\"size\":%d}", event.filename(), event.sha256Hash(), event.fileSize())
        );
    }

    @EventListener
    public void onAssetVersionCreated(AssetVersionCreatedEvent event) {
        auditService.logAction(
                event.userId(),
                "VERSION_UPLOAD",
                "ASSET_VERSION",
                event.versionId(),
                "SUCCESS",
                String.format("{\"versionNumber\":%d,\"parentVersionId\":\"%s\",\"sha256\":\"%s\"}", event.versionNumber(), event.parentVersionId(), event.sha256Hash())
        );
    }

    @EventListener
    public void onAssetAccessed(AssetAccessedEvent event) {
        auditService.logAction(
                event.userId(),
                event.action(),
                "DIGITAL_ASSET",
                event.assetId(),
                "SUCCESS",
                null
        );
    }
}
