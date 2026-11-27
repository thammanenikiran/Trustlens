package com.trustlens.integration.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record AiDocumentComparisonResponse(
        @JsonProperty("doc1_sha256") String doc1Sha256,
        @JsonProperty("doc2_sha256") String doc2Sha256,
        @JsonProperty("exact_hash_match") Boolean exactHashMatch,
        @JsonProperty("doc1_page_count") Integer doc1PageCount,
        @JsonProperty("doc2_page_count") Integer doc2PageCount,
        @JsonProperty("text_exact_match") Boolean textExactMatch,
        @JsonProperty("text_similarity_ratio") Double textSimilarityRatio,
        @JsonProperty("jaccard_token_similarity") Double jaccardTokenSimilarity,
        @JsonProperty("structural_differences") List<Object> structuralDifferences,
        @JsonProperty("processing_duration_ms") Double processingDurationMs
) {}
