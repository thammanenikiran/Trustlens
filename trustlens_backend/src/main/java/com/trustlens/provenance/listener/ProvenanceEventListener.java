package com.trustlens.provenance.listener;

import com.trustlens.asset.event.AssetCreatedEvent;
import com.trustlens.asset.event.AssetVersionCreatedEvent;
import com.trustlens.provenance.entity.ProvenanceEventType;
import com.trustlens.provenance.service.ProvenanceService;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
public class ProvenanceEventListener {

    private final ProvenanceService provenanceService;

    public ProvenanceEventListener(ProvenanceService provenanceService) {
        this.provenanceService = provenanceService;
    }

    @EventListener
    public void onAssetCreated(AssetCreatedEvent event) {
        provenanceService.recordEvent(
                event.assetId(),
                event.versionId(),
                event.ownerId(),
                ProvenanceEventType.ASSET_REGISTERED,
                "User registered digital asset: " + event.filename(),
                null,
                event.sha256Hash(),
                null
        );
        provenanceService.recordEvent(
                event.assetId(),
                event.versionId(),
                event.ownerId(),
                ProvenanceEventType.FILE_UPLOADED,
                "Uploaded binary stream (" + event.mimeType() + ", " + event.fileSize() + " bytes)",
                event.sha256Hash(),
                event.sha256Hash(),
                null
        );
    }

    @EventListener
    public void onAssetVersionCreated(AssetVersionCreatedEvent event) {
        provenanceService.recordEvent(
                event.assetId(),
                event.versionId(),
                event.userId(),
                ProvenanceEventType.VERSION_CREATED,
                "Created asset version " + event.versionNumber() + ": " + event.changeSummary(),
                null,
                event.sha256Hash(),
                "ParentVersion: " + event.parentVersionId()
        );
    }
}
