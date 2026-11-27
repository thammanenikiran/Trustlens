package com.trustlens.integration.ai.dto;

import java.util.List;

public record AiAnalysisRequest(
        String investigationId,
        String analysisJobId,
        String assetId,
        String assetStorageKey,
        String mimeType,
        List<String> requestedMethods
) {}
