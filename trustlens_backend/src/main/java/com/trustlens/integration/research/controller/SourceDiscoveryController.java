package com.trustlens.integration.research.controller;

import com.trustlens.common.ApiResponse;
import com.trustlens.exception.AccessDeniedException;
import com.trustlens.exception.ResourceNotFoundException;
import com.trustlens.exception.ValidationException;
import com.trustlens.integration.research.ResearchServiceClient;
import com.trustlens.integration.research.dto.SourceMatchDto;
import com.trustlens.integration.research.dto.SourceSearchRequest;
import com.trustlens.integration.research.repository.SourceMatchRepository;
import com.trustlens.investigation.entity.Investigation;
import com.trustlens.investigation.repository.InvestigationRepository;
import com.trustlens.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/sources")
@Tag(name = "Source Discovery", description = "Reverse media source discovery and internet reference matching")
public class SourceDiscoveryController {

    private final SourceMatchRepository sourceMatchRepository;
    private final InvestigationRepository investigationRepository;
    private final ResearchServiceClient researchServiceClient;

    public SourceDiscoveryController(
            SourceMatchRepository sourceMatchRepository,
            InvestigationRepository investigationRepository,
            ResearchServiceClient researchServiceClient) {
        this.sourceMatchRepository = sourceMatchRepository;
        this.investigationRepository = investigationRepository;
        this.researchServiceClient = researchServiceClient;
    }

    @PostMapping("/search")
    @Operation(summary = "Initiate external internet source search (Requires user consent)")
    public ResponseEntity<ApiResponse<List<SourceMatchDto>>> searchSources(
            @Valid @RequestBody SourceSearchRequest request) {
        if (!Boolean.TRUE.equals(request.userConsentGranted())) {
            throw new ValidationException("User privacy consent must be explicitly granted before querying external search providers with document attributes.");
        }

        Investigation inv = investigationRepository.findById(request.investigationId())
                .orElseThrow(() -> new ResourceNotFoundException("Investigation", "id", request.investigationId()));

        String currentUserId = SecurityUtils.getCurrentUserId();
        if (!inv.getOwnerId().equals(currentUserId) && !SecurityUtils.isAdmin()) {
            throw new AccessDeniedException("Access denied: You do not own investigation " + request.investigationId());
        }

        List<SourceMatchDto> results = researchServiceClient.discoverSources(inv.getId(), inv.getAssetId(), null);
        return ResponseEntity.ok(ApiResponse.success(results));
    }

    @GetMapping("/{investigationId}")
    @Operation(summary = "Retrieve discovered internet source matches for an investigation")
    public ResponseEntity<ApiResponse<List<SourceMatchDto>>> getSourceMatches(@PathVariable String investigationId) {
        Investigation inv = investigationRepository.findById(investigationId)
                .orElseThrow(() -> new ResourceNotFoundException("Investigation", "id", investigationId));

        String currentUserId = SecurityUtils.getCurrentUserId();
        if (!inv.getOwnerId().equals(currentUserId) && !SecurityUtils.isAdmin()) {
            throw new AccessDeniedException("Access denied: You do not own investigation " + investigationId);
        }

        List<SourceMatchDto> matches = sourceMatchRepository.findByInvestigationIdOrderBySimilarityScoreDesc(investigationId).stream()
                .map(SourceMatchDto::from)
                .toList();

        return ResponseEntity.ok(ApiResponse.success(matches));
    }
}
