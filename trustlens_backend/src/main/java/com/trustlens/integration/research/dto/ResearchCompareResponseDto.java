package com.trustlens.integration.research.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

public record ResearchCompareResponseDto(
        @JsonProperty("comparison_id") String comparisonId,
        @JsonProperty("asset_id") String assetId,
        @JsonProperty("exact_hash_match") Boolean exactHashMatch,
        @JsonProperty("candidate_sha256") String candidateSha256,
        @JsonProperty("reference_sha256") String referenceSha256,
        @JsonProperty("similarity_measurements") Map<String, Object> similarityMeasurements,
        String assessment,
        @JsonProperty("processing_duration_seconds") Double processingDurationSeconds
) {}
