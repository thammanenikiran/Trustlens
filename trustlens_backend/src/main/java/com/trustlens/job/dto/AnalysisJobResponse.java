package com.trustlens.job.dto;

import com.trustlens.job.entity.AnalysisJob;
import com.trustlens.job.entity.JobStatus;
import com.trustlens.job.entity.JobType;

import java.time.Instant;

public record AnalysisJobResponse(
        String id,
        String investigationId,
        String assetId,
        JobType jobType,
        JobStatus status,
        int retryCount,
        String failureReason,
        Instant startedAt,
        Instant completedAt,
        Instant createdAt
) {
    public static AnalysisJobResponse from(AnalysisJob job) {
        return new AnalysisJobResponse(
                job.getId(),
                job.getInvestigation().getId(),
                job.getAssetId(),
                job.getJobType(),
                job.getStatus(),
                job.getRetryCount(),
                job.getFailureReason(),
                job.getStartedAt(),
                job.getCompletedAt(),
                job.getCreatedAt()
        );
    }
}
