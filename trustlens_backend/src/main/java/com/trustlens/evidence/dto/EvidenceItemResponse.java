package com.trustlens.evidence.dto;

import com.trustlens.evidence.entity.EvidenceCategory;
import com.trustlens.evidence.entity.EvidenceItem;
import com.trustlens.evidence.entity.ReferenceTrustLevel;

import java.time.Instant;

public record EvidenceItemResponse(
        String id,
        String investigationId,
        EvidenceCategory category,
        String source,
        String finding,
        String verificationStatus,
        String supportingDetailsJson,
        ReferenceTrustLevel referenceTrustLevel,
        String limitations,
        Instant createdAt
) {
    public static EvidenceItemResponse from(EvidenceItem item) {
        return new EvidenceItemResponse(
                item.getId(),
                item.getInvestigation().getId(),
                item.getCategory(),
                item.getSource(),
                item.getFinding(),
                item.getVerificationStatus(),
                item.getSupportingDetailsJson(),
                item.getReferenceTrustLevel(),
                item.getLimitations(),
                item.getCreatedAt()
        );
    }
}
