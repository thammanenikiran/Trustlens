package com.trustlens.provenance.controller;

import com.trustlens.common.ApiResponse;
import com.trustlens.provenance.dto.ProvenanceEventResponse;
import com.trustlens.provenance.dto.ProvenanceGraphResponse;
import com.trustlens.provenance.dto.ProvenanceValidationResult;
import com.trustlens.provenance.service.ProvenanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/provenance")
@Tag(name = "Provenance Engine", description = "Tamper-evident digital asset lineage, event chaining, and graph inspection")
public class ProvenanceController {

    private final ProvenanceService provenanceService;

    public ProvenanceController(ProvenanceService provenanceService) {
        this.provenanceService = provenanceService;
    }

    @GetMapping("/{assetId}")
    @Operation(summary = "Get complete chronological provenance timeline for an asset")
    public ResponseEntity<ApiResponse<List<ProvenanceEventResponse>>> getTimeline(@PathVariable String assetId) {
        return ResponseEntity.ok(ApiResponse.success(provenanceService.getTimeline(assetId)));
    }

    @GetMapping("/{assetId}/timeline")
    @Operation(summary = "Get chronological provenance event timeline for an asset")
    public ResponseEntity<ApiResponse<List<ProvenanceEventResponse>>> getTimelineExplicit(@PathVariable String assetId) {
        return ResponseEntity.ok(ApiResponse.success(provenanceService.getTimeline(assetId)));
    }

    @GetMapping("/{assetId}/graph")
    @Operation(summary = "Retrieve visual graph nodes and relationships for asset provenance")
    public ResponseEntity<ApiResponse<ProvenanceGraphResponse>> getProvenanceGraph(@PathVariable String assetId) {
        return ResponseEntity.ok(ApiResponse.success(provenanceService.getProvenanceGraph(assetId)));
    }

    @GetMapping("/{assetId}/validate")
    @Operation(summary = "Verify tamper-evident cryptographic hash chain of asset provenance")
    public ResponseEntity<ApiResponse<ProvenanceValidationResult>> validateChain(@PathVariable String assetId) {
        return ResponseEntity.ok(ApiResponse.success(provenanceService.validateProvenanceChain(assetId)));
    }
}
