package com.trustlens.integration.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record AiImageComparisonResponse(
        @JsonProperty("file1_sha256") String file1Sha256,
        @JsonProperty("file2_sha256") String file2Sha256,
        @JsonProperty("exact_hash_match") Boolean exactHashMatch,
        @JsonProperty("dimensions_match") Boolean dimensionsMatch,
        @JsonProperty("file1_dimensions") List<Integer> file1Dimensions,
        @JsonProperty("file2_dimensions") List<Integer> file2Dimensions,
        @JsonProperty("structural_similarity_ssim") Double structuralSimilaritySsim,
        @JsonProperty("perceptual_hash_difference") Integer perceptualHashDifference,
        @JsonProperty("histogram_correlation") Double histogramCorrelation,
        @JsonProperty("visual_similarity_assessment") String visualSimilarityAssessment,
        @JsonProperty("processing_duration_ms") Double processingDurationMs
) {}
