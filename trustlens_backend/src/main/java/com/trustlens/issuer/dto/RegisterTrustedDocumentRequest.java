package com.trustlens.issuer.dto;

import com.trustlens.issuer.entity.DocumentCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record RegisterTrustedDocumentRequest(
        @NotBlank(message = "Document identifier is required")
        String documentIdentifier,

        @NotNull(message = "Document category is required")
        DocumentCategory documentCategory,

        @NotBlank(message = "Recipient reference is required")
        String recipientReference,

        @NotBlank(message = "Asset ID is required")
        String assetId,

        @NotNull(message = "Issue date is required")
        LocalDate issueDate,

        LocalDate expiryDate
) {}
