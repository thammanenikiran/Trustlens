-- V4: Investigations, Analysis Jobs, Results, and Evidence Schema

CREATE TABLE investigations (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    owner_id VARCHAR(36) NOT NULL,
    asset_id VARCHAR(36) NOT NULL,
    title VARCHAR(255) NOT NULL,
    content_category VARCHAR(50) NOT NULL, -- IMAGE, VIDEO, DOCUMENT
    source_url VARCHAR(1000) NULL,
    user_claim_context TEXT NULL,
    selected_methods_json TEXT NULL,
    reference_asset_id VARCHAR(36) NULL,
    processing_status VARCHAR(50) NOT NULL DEFAULT 'CREATED', -- CREATED, UPLOADED, QUEUED, PROCESSING, PARTIALLY_COMPLETED, COMPLETED, FAILED, CANCELLED
    authenticity_assessment VARCHAR(50) NOT NULL DEFAULT 'UNVERIFIED', -- VERIFIED_PROVENANCE, INTEGRITY_VERIFIED, INTEGRITY_MISMATCH, POTENTIALLY_MANIPULATED, POTENTIALLY_MISLEADING, UNVERIFIED, INCONCLUSIVE
    assessment_summary TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_investigation_owner FOREIGN KEY (owner_id) REFERENCES users (id),
    CONSTRAINT fk_investigation_asset FOREIGN KEY (asset_id) REFERENCES digital_assets (id),
    CONSTRAINT fk_investigation_ref_asset FOREIGN KEY (reference_asset_id) REFERENCES digital_assets (id) ON DELETE SET NULL,
    INDEX idx_investigation_owner (owner_id),
    INDEX idx_investigation_status (processing_status),
    INDEX idx_investigation_assessment (authenticity_assessment)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE analysis_jobs (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    investigation_id VARCHAR(36) NOT NULL,
    asset_id VARCHAR(36) NOT NULL,
    job_type VARCHAR(100) NOT NULL, -- METADATA_EXTRACTION, HASH_VERIFICATION, SIGNATURE_VERIFICATION, QR_VERIFICATION, REFERENCE_COMPARISON, PROVENANCE_VERIFICATION, IMAGE_FORENSIC, VIDEO_FORENSIC, AUDIO_FORENSIC, DOCUMENT_FORENSIC, OCR_EXTRACTION, INTERNET_SOURCE_DISCOVERY
    status VARCHAR(50) NOT NULL DEFAULT 'QUEUED', -- QUEUED, RUNNING, COMPLETED, FAILED, CANCELLED
    retry_count INT NOT NULL DEFAULT 0,
    max_retries INT NOT NULL DEFAULT 3,
    failure_reason TEXT NULL,
    started_at TIMESTAMP NULL,
    completed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_jobs_investigation FOREIGN KEY (investigation_id) REFERENCES investigations (id) ON DELETE CASCADE,
    CONSTRAINT fk_jobs_asset FOREIGN KEY (asset_id) REFERENCES digital_assets (id),
    INDEX idx_jobs_status (status),
    INDEX idx_jobs_type (job_type),
    INDEX idx_jobs_investigation (investigation_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE analysis_results (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    job_id VARCHAR(36) NOT NULL,
    investigation_id VARCHAR(36) NOT NULL,
    result_status VARCHAR(50) NOT NULL, -- SUCCESS, FAILED, SKIPPED, NOT_APPLICABLE, SERVICE_UNAVAILABLE
    result_data_json LONGTEXT NULL,
    confidence_score DOUBLE NULL,
    model_info_json TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_results_job FOREIGN KEY (job_id) REFERENCES analysis_jobs (id) ON DELETE CASCADE,
    CONSTRAINT fk_results_investigation FOREIGN KEY (investigation_id) REFERENCES investigations (id) ON DELETE CASCADE,
    INDEX idx_results_investigation (investigation_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE evidence_items (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    investigation_id VARCHAR(36) NOT NULL,
    category VARCHAR(50) NOT NULL, -- CRYPTOGRAPHIC, ISSUER, PROVENANCE, METADATA, REFERENCE_COMPARISON, FORENSIC, INTERNET_SOURCE
    source VARCHAR(255) NOT NULL,
    finding TEXT NOT NULL,
    verification_status VARCHAR(50) NOT NULL, -- VERIFIED, UNVERIFIED, CONFLICT, FAILED
    supporting_details_json LONGTEXT NULL,
    reference_trust_level VARCHAR(50) NOT NULL DEFAULT 'UNKNOWN', -- AUTHORITATIVE_ISSUER, INDEPENDENT_VERIFIED, UNTRUSTED_USER, UNKNOWN
    limitations TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_evidence_investigation FOREIGN KEY (investigation_id) REFERENCES investigations (id) ON DELETE CASCADE,
    INDEX idx_evidence_investigation (investigation_id),
    INDEX idx_evidence_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
