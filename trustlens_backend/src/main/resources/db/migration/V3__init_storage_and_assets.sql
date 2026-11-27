-- V3: Digital Assets, Asset Versions, and File Metadata Schema

CREATE TABLE digital_assets (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    owner_id VARCHAR(36) NOT NULL,
    organization_id VARCHAR(36) NULL,
    original_filename VARCHAR(255) NOT NULL,
    storage_key VARCHAR(500) NOT NULL,
    file_type VARCHAR(50) NOT NULL, -- IMAGE, VIDEO, DOCUMENT, OTHER
    mime_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    sha256_hash VARCHAR(64) NOT NULL,
    visibility VARCHAR(50) NOT NULL DEFAULT 'PRIVATE', -- PRIVATE, ORGANIZATION, PUBLIC
    security_scan_status VARCHAR(50) NOT NULL DEFAULT 'PASSED', -- PENDING, PASSED, FAILED, QUARANTINED
    current_version_number INT NOT NULL DEFAULT 1,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, ARCHIVED, DELETED
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_assets_owner FOREIGN KEY (owner_id) REFERENCES users (id),
    CONSTRAINT fk_assets_org FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE SET NULL,
    INDEX idx_assets_owner (owner_id),
    INDEX idx_assets_org (organization_id),
    INDEX idx_assets_hash (sha256_hash),
    INDEX idx_assets_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE asset_versions (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    asset_id VARCHAR(36) NOT NULL,
    version_number INT NOT NULL,
    parent_version_id VARCHAR(36) NULL,
    storage_key VARCHAR(500) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    file_size BIGINT NOT NULL,
    sha256_hash VARCHAR(64) NOT NULL,
    mime_type VARCHAR(100) NOT NULL,
    change_summary VARCHAR(500) NULL,
    created_by VARCHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_asset_version UNIQUE (asset_id, version_number),
    CONSTRAINT fk_version_asset FOREIGN KEY (asset_id) REFERENCES digital_assets (id) ON DELETE CASCADE,
    CONSTRAINT fk_version_parent FOREIGN KEY (parent_version_id) REFERENCES asset_versions (id) ON DELETE SET NULL,
    CONSTRAINT fk_version_creator FOREIGN KEY (created_by) REFERENCES users (id),
    INDEX idx_version_hash (sha256_hash)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE file_metadata (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    asset_id VARCHAR(36) NOT NULL,
    version_id VARCHAR(36) NULL,
    raw_metadata_json LONGTEXT NULL,
    extracted_fields_json LONGTEXT NULL,
    exif_present BOOLEAN NOT NULL DEFAULT FALSE,
    dimensions VARCHAR(50) NULL,
    camera_make VARCHAR(100) NULL,
    camera_model VARCHAR(100) NULL,
    software VARCHAR(255) NULL,
    creation_timestamp TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_metadata_asset FOREIGN KEY (asset_id) REFERENCES digital_assets (id) ON DELETE CASCADE,
    CONSTRAINT fk_metadata_version FOREIGN KEY (version_id) REFERENCES asset_versions (id) ON DELETE CASCADE,
    INDEX idx_metadata_asset (asset_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
