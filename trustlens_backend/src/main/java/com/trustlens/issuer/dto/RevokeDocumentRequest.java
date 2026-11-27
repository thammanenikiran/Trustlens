package com.trustlens.issuer.dto;

import jakarta.validation.constraints.NotBlank;

public record RevokeDocumentRequest(
        @NotBlank(message = "Revocation reason is required")
        String reason
) {}
