package com.trustlens.integration.ai.dto;

import java.util.Map;

public record AiAnalysisResponse(
        String investigationId,
        String analysisJobId,
        String status, // COMPLETED, FAILED, IN_PROGRESS
        String findings,
        String modelIdentifier,
        String modelVersion,
        Double confidence,
        Map<String, Object> supportingEvidence,
        String limitations
) {}
