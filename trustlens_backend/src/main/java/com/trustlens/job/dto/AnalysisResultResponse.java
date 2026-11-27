package com.trustlens.job.dto;

import com.trustlens.job.entity.AnalysisResult;

import java.time.Instant;

public record AnalysisResultResponse(
        String id,
        String jobId,
        String investigationId,
        String resultStatus,
        String resultDataJson,
        Double confidenceScore,
        String modelInfoJson,
        Instant createdAt
) {
    public static AnalysisResultResponse from(AnalysisResult res) {
        return new AnalysisResultResponse(
                res.getId(),
                res.getJob().getId(),
                res.getInvestigationId(),
                res.getResultStatus(),
                res.getResultDataJson(),
                res.getConfidenceScore(),
                res.getModelInfoJson(),
                res.getCreatedAt()
        );
    }
}
