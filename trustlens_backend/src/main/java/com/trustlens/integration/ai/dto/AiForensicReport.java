package com.trustlens.integration.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

public record AiForensicReport(
        @JsonProperty("analysis_id") String analysisId,
        @JsonProperty("asset_id") String assetId,
        @JsonProperty("file_name") String fileName,
        @JsonProperty("file_type") String fileType,
        @JsonProperty("file_size_bytes") Long fileSizeBytes,
        @JsonProperty("sha256_hash") String sha256Hash,
        @JsonProperty("analysis_timestamp") String analysisTimestamp,
        @JsonProperty("extracted_metadata") Map<String, Object> extractedMetadata,
        @JsonProperty("forensic_techniques_executed") List<String> forensicTechniquesExecuted,
        @JsonProperty("individual_findings") List<AiFindingItem> individualFindings,
        @JsonProperty("evidence_references") List<AiEvidenceReference> evidenceReferences,
        @JsonProperty("reference_integrity_result") AiReferenceIntegrityResult referenceIntegrityResult,
        @JsonProperty("analysis_limitations") List<String> analysisLimitations,
        @JsonProperty("unavailable_capabilities") List<String> unavailableCapabilities,
        @JsonProperty("processing_duration_ms") Double processingDurationMs,
        @JsonProperty("overall_assessment") AiOverallAssessment overallAssessment
) {
    public record AiFindingItem(
            String technique,
            String status,
            String details,
            @JsonProperty("confidence_metric") Object confidenceMetric
    ) {}

    public record AiEvidenceReference(
            String type,
            String description,
            String data,
            String timestamp,
            @JsonProperty("page_number") Integer pageNumber
    ) {}

    public record AiReferenceIntegrityResult(
            @JsonProperty("reference_hash_provided") String referenceHashProvided,
            @JsonProperty("computed_hash") String computedHash,
            @JsonProperty("matches_reference") Boolean matchesReference,
            @JsonProperty("provenance_status") String provenanceStatus,
            @JsonProperty("provenance_note") String provenanceNote
    ) {}

    public record AiOverallAssessment(
            String verdict,
            String summary,
            List<String> caveats
    ) {}
}
