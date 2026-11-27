package com.trustlens.integration.research.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SourceSearchRequest(
        @NotBlank(message = "Investigation ID is required")
        String investigationId,

        @NotNull(message = "Explicit user privacy consent is mandatory for external internet research")
        Boolean userConsentGranted
) {}
