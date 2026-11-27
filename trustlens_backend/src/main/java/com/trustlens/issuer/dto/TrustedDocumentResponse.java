package com.trustlens.issuer.dto;

import com.trustlens.issuer.entity.DocumentCategory;
import com.trustlens.issuer.entity.TrustedDocument;
import com.trustlens.issuer.entity.TrustedDocumentStatus;

import java.time.Instant;
import java.time.LocalDate;

public record TrustedDocumentResponse(
        String id,
        String organizationId,
        String organizationName,
        String documentIdentifier,
        DocumentCategory documentCategory,
        String issuerId,
        String recipientReference,
        String assetId,
        String sha256Hash,
        LocalDate issueDate,
        LocalDate expiryDate,
        int documentVersion,
        TrustedDocumentStatus status,
        String revocationReason,
        Instant revokedAt,
        Instant createdAt
) {
    public static TrustedDocumentResponse from(TrustedDocument doc) {
        return new TrustedDocumentResponse(
                doc.getId(),
                doc.getOrganization().getId(),
                doc.getOrganization().getName(),
                doc.getDocumentIdentifier(),
                doc.getDocumentCategory(),
                doc.getIssuer().getId(),
                doc.getRecipientReference(),
                doc.getAsset().getId(),
                doc.getSha256Hash(),
                doc.getIssueDate(),
                doc.getExpiryDate(),
                doc.getDocumentVersion(),
                doc.getStatus(),
                doc.getRevocationReason(),
                doc.getRevokedAt(),
                doc.getCreatedAt()
        );
    }
}
