package com.trustlens.integration.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record AiHashVerificationResponse(
        @JsonProperty("computed_sha256") String computedSha256,
        @JsonProperty("file_size_bytes") Long fileSizeBytes,
        @JsonProperty("detected_mime_type") String detectedMimeType,
        @JsonProperty("reference_hash") String referenceHash,
        @JsonProperty("is_match") Boolean isMatch,
        @JsonProperty("provenance_status") String provenanceStatus,
        String message
) {}
