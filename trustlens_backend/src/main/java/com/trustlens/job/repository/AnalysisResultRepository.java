package com.trustlens.job.repository;

import com.trustlens.job.entity.AnalysisResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AnalysisResultRepository extends JpaRepository<AnalysisResult, String> {
    List<AnalysisResult> findByInvestigationIdOrderByCreatedAtAsc(String investigationId);
    Optional<AnalysisResult> findByJobId(String jobId);
}
