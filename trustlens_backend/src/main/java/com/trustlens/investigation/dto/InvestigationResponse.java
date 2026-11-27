package com.trustlens.investigation.dto;

import com.trustlens.asset.entity.FileType;
import com.trustlens.investigation.entity.AuthenticityAssessment;
import com.trustlens.investigation.entity.Investigation;
import com.trustlens.investigation.entity.ProcessingStatus;

import java.time.Instant;

public record InvestigationResponse(
        String id,
        String ownerId,
        String assetId,
        String title,
        FileType contentCategory,
        String sourceUrl,
        String userClaimContext,
        String selectedMethodsJson,
        String referenceAssetId,
        ProcessingStatus processingStatus,
        AuthenticityAssessment authenticityAssessment,
        String assessmentSummary,
        Instant createdAt,
        Instant updatedAt
) {
    public static InvestigationResponse from(Investigation inv) {
        return new InvestigationResponse(
                inv.getId(),
                inv.getOwnerId(),
                inv.getAssetId(),
                inv.getTitle(),
                inv.getContentCategory(),
                inv.getSourceUrl(),
                inv.getUserClaimContext(),
                inv.getSelectedMethodsJson(),
                inv.getReferenceAssetId(),
                inv.getProcessingStatus(),
                inv.getAuthenticityAssessment(),
                inv.getAssessmentSummary(),
                inv.getCreatedAt(),
                inv.getUpdatedAt()
        );
    }
}
