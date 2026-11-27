package com.trustlens.investigation.service;

import com.trustlens.evidence.dto.EvidenceItemResponse;
import com.trustlens.investigation.dto.*;
import com.trustlens.job.dto.AnalysisResultResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface InvestigationService {
    InvestigationResponse createInvestigation(CreateInvestigationRequest request);
    InvestigationResponse getInvestigationById(String id);
    Page<InvestigationResponse> listMyInvestigations(Pageable pageable);
    InvestigationStatusResponse getInvestigationStatus(String id);
    void cancelInvestigation(String id);
    void retryFailedJobs(String id);
    List<EvidenceItemResponse> getEvidence(String id);
    List<AnalysisResultResponse> getResults(String id);
    java.util.Map<String, Object> getUserDashboardStats();
}
