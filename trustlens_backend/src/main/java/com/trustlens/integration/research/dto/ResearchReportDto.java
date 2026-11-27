package com.trustlens.integration.research.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

public record ResearchReportDto(
        @JsonProperty("research_id") String researchId,
        @JsonProperty("asset_id") String assetId,
        @JsonProperty("research_type") String researchType,
        @JsonProperty("search_queries") List<String> searchQueries,
        @JsonProperty("providers_executed") List<ResearchProviderReport> providersExecuted,
        @JsonProperty("source_urls") List<String> sourceUrls,
        List<ResearchSourceItem> sources,
        @JsonProperty("reference_matches") List<ResearchReferenceMatch> referenceMatches,
        @JsonProperty("similarity_measurements") List<Map<String, Object>> similarityMeasurements,
        @JsonProperty("supporting_evidence") List<ResearchEvidenceItem> supportingEvidence,
        @JsonProperty("conflicting_evidence") List<ResearchEvidenceItem> conflictingEvidence,
        @JsonProperty("provider_availability") Map<String, Object> providerAvailability,
        @JsonProperty("research_limitations") List<String> researchLimitations,
        @JsonProperty("overall_assessment") ResearchOverallAssessment overallAssessment,
        @JsonProperty("processing_duration_seconds") Double processingDurationSeconds,
        @JsonProperty("created_at") String createdAt
) {
    public record ResearchProviderReport(
            String name,
            String status,
            String details,
            @JsonProperty("duration_ms") Double durationMs
    ) {}

    public record ResearchSourceItem(
            String url,
            String title,
            @JsonProperty("publication_date") String publicationDate,
            @JsonProperty("retrieval_timestamp") String retrievalTimestamp,
            String domain,
            @JsonProperty("is_official_domain") Boolean isOfficialDomain,
            @JsonProperty("domain_category") String domainCategory,
            String snippet,
            @JsonProperty("relevance_score") Double relevanceScore
    ) {}

    public record ResearchReferenceMatch(
            @JsonProperty("reference_id") String referenceId,
            @JsonProperty("reference_url") String referenceUrl,
            @JsonProperty("match_type") String matchType,
            @JsonProperty("similarity_score") Double similarityScore,
            @JsonProperty("details") Object details
    ) {}

    public record ResearchEvidenceItem(
            @JsonProperty("claim_or_observation") String claimOrObservation,
            @JsonProperty("source_url") String sourceUrl,
            Boolean supporting,
            String reasoning,
            @JsonProperty("confidence_assessment") String confidenceAssessment
    ) {}

    public record ResearchOverallAssessment(
            String status,
            String summary,
            List<String> limitations,
            List<String> recommendations
    ) {}
}
