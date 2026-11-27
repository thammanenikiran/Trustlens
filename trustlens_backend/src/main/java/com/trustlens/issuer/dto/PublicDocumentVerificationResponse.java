package com.trustlens.issuer.dto;

import com.trustlens.issuer.entity.DocumentCategory;
import com.trustlens.issuer.entity.TrustedDocumentStatus;

import java.time.LocalDate;

public record PublicDocumentVerificationResponse(
        String documentIdentifier,
        String organizationName,
        DocumentCategory documentCategory,
        TrustedDocumentStatus status,
        LocalDate issueDate,
        boolean isHashMatched,
        String message
) {}
