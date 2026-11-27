package com.trustlens.issuer.dto;

import com.trustlens.issuer.entity.IssuerApplication;
import com.trustlens.issuer.entity.IssuerApplicationStatus;

import java.time.Instant;

public record IssuerApplicationResponse(
        String id,
        String organizationId,
        String organizationName,
        String applicantId,
        IssuerApplicationStatus status,
        String reviewerId,
        String decisionReason,
        Instant reviewedAt,
        String supportingDocsMeta,
        Instant createdAt
) {
    public static IssuerApplicationResponse from(IssuerApplication app) {
        return new IssuerApplicationResponse(
                app.getId(),
                app.getOrganization().getId(),
                app.getOrganization().getName(),
                app.getApplicant().getId(),
                app.getStatus(),
                app.getReviewer() != null ? app.getReviewer().getId() : null,
                app.getDecisionReason(),
                app.getReviewedAt(),
                app.getSupportingDocsMeta(),
                app.getCreatedAt()
        );
    }
}
