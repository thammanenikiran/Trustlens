-- V5: Trusted Document Registry, Provenance Engine, and Verification Schema

CREATE TABLE trusted_documents (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    organization_id VARCHAR(36) NOT NULL,
    document_identifier VARCHAR(100) NOT NULL, -- e.g., Certificate/Enrollment/Contract No.
    document_category VARCHAR(50) NOT NULL, -- ACADEMIC_MARKSHEET, DEGREE_CERTIFICATE, OFFER_LETTER, CONTRACT, OFFICIAL_RECORD, OTHER
    issuer_id VARCHAR(36) NOT NULL,
    recipient_reference VARCHAR(255) NOT NULL, -- Pseudonymized or authorized recipient identifier
    asset_id VARCHAR(36) NOT NULL,
    sha256_hash VARCHAR(64) NOT NULL,
    issue_date DATE NOT NULL,
    expiry_date DATE NULL,
    document_version INT NOT NULL DEFAULT 1,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, REVOKED, EXPIRED
    revocation_reason TEXT NULL,
    revoked_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_org_doc_id UNIQUE (organization_id, document_identifier),
    CONSTRAINT fk_trusted_doc_org FOREIGN KEY (organization_id) REFERENCES organizations (id),
    CONSTRAINT fk_trusted_doc_issuer FOREIGN KEY (issuer_id) REFERENCES users (id),
    CONSTRAINT fk_trusted_doc_asset FOREIGN KEY (asset_id) REFERENCES digital_assets (id),
    INDEX idx_trusted_doc_hash (sha256_hash),
    INDEX idx_trusted_doc_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE verification_requests (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    document_id VARCHAR(36) NULL,
    requester_id VARCHAR(36) NOT NULL,
    asset_id VARCHAR(36) NOT NULL,
    verification_type VARCHAR(50) NOT NULL, -- OFFICIAL_ISSUER, PUBLIC_REGISTRY, HASH_MATCH
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING', -- PENDING, VERIFIED, MISMATCH, REJECTED
    details_json TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_verif_req_doc FOREIGN KEY (document_id) REFERENCES trusted_documents (id) ON DELETE SET NULL,
    CONSTRAINT fk_verif_req_user FOREIGN KEY (requester_id) REFERENCES users (id),
    CONSTRAINT fk_verif_req_asset FOREIGN KEY (asset_id) REFERENCES digital_assets (id),
    INDEX idx_verif_req_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE verification_results (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    request_id VARCHAR(36) NOT NULL,
    verification_code VARCHAR(64) NOT NULL UNIQUE,
    status VARCHAR(50) NOT NULL, -- VERIFIED, MISMATCH, UNVERIFIED, REVOKED
    summary TEXT NOT NULL,
    evidence_reference VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_verif_res_req FOREIGN KEY (request_id) REFERENCES verification_requests (id) ON DELETE CASCADE,
    INDEX idx_verif_code (verification_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE provenance_events (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    asset_id VARCHAR(36) NOT NULL,
    version_id VARCHAR(36) NULL,
    actor_id VARCHAR(36) NULL,
    event_type VARCHAR(50) NOT NULL, -- ASSET_REGISTERED, FILE_UPLOADED, VERSION_CREATED, METADATA_EXTRACTED, REFERENCE_ADDED, HASH_VERIFIED, SIGNATURE_VERIFIED, DOCUMENT_COMPARED, ISSUER_VERIFIED, ANALYSIS_COMPLETED, DOCUMENT_REVOKED
    sequence_number BIGINT NOT NULL,
    source_info VARCHAR(255) NOT NULL,
    input_hash VARCHAR(64) NULL,
    output_hash VARCHAR(64) NULL,
    previous_event_hash VARCHAR(64) NOT NULL,
    current_event_hash VARCHAR(64) NOT NULL,
    supporting_evidence_ref VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_asset_seq UNIQUE (asset_id, sequence_number),
    CONSTRAINT fk_prov_asset FOREIGN KEY (asset_id) REFERENCES digital_assets (id) ON DELETE CASCADE,
    CONSTRAINT fk_prov_actor FOREIGN KEY (actor_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_prov_event_type (event_type),
    INDEX idx_prov_cur_hash (current_event_hash)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE provenance_relationships (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    parent_asset_id VARCHAR(36) NOT NULL,
    child_asset_id VARCHAR(36) NOT NULL,
    relationship_type VARCHAR(50) NOT NULL, -- DERIVED_FROM, DUPLICATE_OF, CONVERTED_FROM, COMPONENT_OF
    confidence_notes VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_parent_child_rel UNIQUE (parent_asset_id, child_asset_id, relationship_type),
    CONSTRAINT fk_rel_parent FOREIGN KEY (parent_asset_id) REFERENCES digital_assets (id) ON DELETE CASCADE,
    CONSTRAINT fk_rel_child FOREIGN KEY (child_asset_id) REFERENCES digital_assets (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE source_matches (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    investigation_id VARCHAR(36) NOT NULL,
    asset_id VARCHAR(36) NOT NULL,
    source_url VARCHAR(1000) NOT NULL,
    title VARCHAR(255) NULL,
    publisher VARCHAR(255) NULL,
    publication_date DATE NULL,
    similarity_score DOUBLE NULL,
    source_trust_level VARCHAR(50) NOT NULL DEFAULT 'UNKNOWN',
    match_context TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_source_match_inv FOREIGN KEY (investigation_id) REFERENCES investigations (id) ON DELETE CASCADE,
    CONSTRAINT fk_source_match_asset FOREIGN KEY (asset_id) REFERENCES digital_assets (id),
    INDEX idx_source_match_inv (investigation_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE document_comparisons (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    investigation_id VARCHAR(36) NOT NULL,
    submitted_asset_id VARCHAR(36) NOT NULL,
    reference_asset_id VARCHAR(36) NULL,
    trusted_document_id VARCHAR(36) NULL,
    hash_match BOOLEAN NOT NULL DEFAULT FALSE,
    added_text_json LONGTEXT NULL,
    removed_text_json LONGTEXT NULL,
    modified_text_json LONGTEXT NULL,
    metadata_diff_json LONGTEXT NULL,
    comparison_summary TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_doc_comp_inv FOREIGN KEY (investigation_id) REFERENCES investigations (id) ON DELETE CASCADE,
    CONSTRAINT fk_doc_comp_submitted FOREIGN KEY (submitted_asset_id) REFERENCES digital_assets (id),
    CONSTRAINT fk_doc_comp_ref FOREIGN KEY (reference_asset_id) REFERENCES digital_assets (id) ON DELETE SET NULL,
    CONSTRAINT fk_doc_comp_trusted FOREIGN KEY (trusted_document_id) REFERENCES trusted_documents (id) ON DELETE SET NULL,
    INDEX idx_doc_comp_inv (investigation_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
