package com.trustlens.investigation.controller;

import com.trustlens.common.ApiResponse;
import com.trustlens.common.PageResponse;
import com.trustlens.evidence.dto.EvidenceItemResponse;
import com.trustlens.investigation.dto.*;
import com.trustlens.investigation.service.InvestigationService;
import com.trustlens.job.dto.AnalysisResultResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/investigations")
@Tag(name = "Investigations", description = "Multimodal content authenticity and provenance investigation lifecycle")
public class InvestigationController {

    private final InvestigationService investigationService;

    public InvestigationController(InvestigationService investigationService) {
        this.investigationService = investigationService;
    }

    @GetMapping("/dashboard-stats")
    @Operation(summary = "Get user investigation summary metrics")
    public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> getDashboardStats() {
        return ResponseEntity.ok(ApiResponse.success(investigationService.getUserDashboardStats()));
    }

    @PostMapping
    @Operation(summary = "Initiate a new digital content investigation")
    public ResponseEntity<ApiResponse<InvestigationResponse>> createInvestigation(
            @Valid @RequestBody CreateInvestigationRequest request) {
        InvestigationResponse response = investigationService.createInvestigation(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Investigation initiated and queued for analysis"));
    }

    @GetMapping
    @Operation(summary = "List investigations owned by the authenticated user")
    public ResponseEntity<ApiResponse<PageResponse<InvestigationResponse>>> listMyInvestigations(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(investigationService.listMyInvestigations(pageable))));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Retrieve investigation details by ID")
    public ResponseEntity<ApiResponse<InvestigationResponse>> getInvestigationById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(investigationService.getInvestigationById(id)));
    }

    @GetMapping("/{id}/status")
    @Operation(summary = "Track processing status and job progression of an investigation")
    public ResponseEntity<ApiResponse<InvestigationStatusResponse>> getInvestigationStatus(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(investigationService.getInvestigationStatus(id)));
    }

    @GetMapping("/{id}/results")
    @Operation(summary = "Retrieve forensic and analysis job results for an investigation")
    public ResponseEntity<ApiResponse<List<AnalysisResultResponse>>> getResults(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(investigationService.getResults(id)));
    }

    @GetMapping("/{id}/evidence")
    @Operation(summary = "Retrieve structured evidence items and verification findings")
    public ResponseEntity<ApiResponse<List<EvidenceItemResponse>>> getEvidence(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(investigationService.getEvidence(id)));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel an in-progress investigation")
    public ResponseEntity<ApiResponse<Void>> cancelInvestigation(@PathVariable String id) {
        investigationService.cancelInvestigation(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Investigation cancelled successfully"));
    }

    @PostMapping("/{id}/retry")
    @Operation(summary = "Retry failed analysis jobs in an eligible investigation")
    public ResponseEntity<ApiResponse<Void>> retryFailedJobs(@PathVariable String id) {
        investigationService.retryFailedJobs(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Eligible failed jobs re-queued for processing"));
    }
}
