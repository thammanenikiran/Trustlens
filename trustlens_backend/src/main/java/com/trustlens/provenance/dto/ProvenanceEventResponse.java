package com.trustlens.provenance.dto;

import com.trustlens.provenance.entity.ProvenanceEvent;
import com.trustlens.provenance.entity.ProvenanceEventType;

import java.time.Instant;

public record ProvenanceEventResponse(
        String id,
        String assetId,
        String versionId,
        String actorId,
        ProvenanceEventType eventType,
        long sequenceNumber,
        String sourceInfo,
        String inputHash,
        String outputHash,
        String previousEventHash,
        String currentEventHash,
        String supportingEvidenceRef,
        Instant createdAt
) {
    public static ProvenanceEventResponse from(ProvenanceEvent e) {
        return new ProvenanceEventResponse(
                e.getId(),
                e.getAssetId(),
                e.getVersionId(),
                e.getActorId(),
                e.getEventType(),
                e.getSequenceNumber(),
                e.getSourceInfo(),
                e.getInputHash(),
                e.getOutputHash(),
                e.getPreviousEventHash(),
                e.getCurrentEventHash(),
                e.getSupportingEvidenceRef(),
                e.getCreatedAt()
        );
    }
}
