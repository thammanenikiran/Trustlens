package com.trustlens.job.repository;

import com.trustlens.job.entity.AnalysisJob;
import com.trustlens.job.entity.JobStatus;
import com.trustlens.job.entity.JobType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AnalysisJobRepository extends JpaRepository<AnalysisJob, String> {

    List<AnalysisJob> findByInvestigationIdOrderByCreatedAtAsc(String investigationId);

    List<AnalysisJob> findByStatusOrderByCreatedAtAsc(JobStatus status);

    Optional<AnalysisJob> findByInvestigationIdAndJobType(String investigationId, JobType jobType);

    @Query("SELECT j FROM AnalysisJob j WHERE j.status = 'QUEUED' AND j.retryCount < j.maxRetries ORDER BY j.createdAt ASC")
    List<AnalysisJob> findEligiblePendingJobs();

    long countByStatus(JobStatus status);
}
