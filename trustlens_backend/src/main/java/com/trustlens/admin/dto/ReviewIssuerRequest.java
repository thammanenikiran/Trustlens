package com.trustlens.admin.dto;

import jakarta.validation.constraints.NotBlank;

public record ReviewIssuerRequest(
        @NotBlank(message = "Decision reason or note is required")
        String decisionReason
) {}
