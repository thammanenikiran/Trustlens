package com.trustlens.investigation.dto;

import com.trustlens.investigation.entity.AuthenticityAssessment;
import com.trustlens.investigation.entity.ProcessingStatus;

public record InvestigationStatusResponse(
        String investigationId,
        ProcessingStatus processingStatus,
        AuthenticityAssessment authenticityAssessment,
        int totalJobs,
        int completedJobs,
        int failedJobs,
        int queuedJobs
) {}
