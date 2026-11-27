package com.trustlens.report.dto;

import com.trustlens.evidence.dto.EvidenceItemResponse;
import com.trustlens.investigation.dto.InvestigationResponse;
import com.trustlens.job.dto.AnalysisResultResponse;
import com.trustlens.provenance.dto.ProvenanceEventResponse;

import java.time.Instant;
import java.util.List;

public record InvestigationReportDto(
        String reportId,
        InvestigationResponse investigation,
        String submittedFilename,
        String submittedSha256,
        String submittedMimeType,
        long submittedFileSize,
        boolean isPartial,
        List<EvidenceItemResponse> evidenceItems,
        List<AnalysisResultResponse> analysisResults,
        List<ProvenanceEventResponse> provenanceTimeline,
        String authenticityAssessment,
        String assessmentSummary,
        List<String> limitations,
        List<String> recommendedNextActions,
        Instant generatedAt
) {}
