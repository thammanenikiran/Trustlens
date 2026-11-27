package com.trustlens.job.service;

import com.trustlens.job.dto.AnalysisJobResponse;
import com.trustlens.job.dto.AnalysisResultResponse;
import com.trustlens.job.entity.AnalysisJob;
import com.trustlens.job.entity.JobType;

import java.util.List;

public interface AnalysisJobService {
    void createJobsForInvestigation(String investigationId, List<JobType> selectedTypes);
    void runPendingJobs();
    void retryJob(String jobId);
    List<AnalysisJobResponse> getJobsForInvestigation(String investigationId);
    List<AnalysisResultResponse> getResultsForInvestigation(String investigationId);
}
