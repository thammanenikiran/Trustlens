-- V6: Reports, Notifications, Audit Logs, and Integration Configurations

CREATE TABLE reports (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    investigation_id VARCHAR(36) NOT NULL,
    generated_by VARCHAR(36) NOT NULL,
    report_format VARCHAR(20) NOT NULL, -- JSON, PDF, CSV
    storage_key VARCHAR(500) NULL,
    summary TEXT NULL,
    is_partial BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reports_inv FOREIGN KEY (investigation_id) REFERENCES investigations (id) ON DELETE CASCADE,
    CONSTRAINT fk_reports_generator FOREIGN KEY (generated_by) REFERENCES users (id),
    INDEX idx_reports_inv (investigation_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE notifications (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL,
    title VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    notification_type VARCHAR(50) NOT NULL, -- INVESTIGATION_COMPLETED, INVESTIGATION_FAILED, VERIFICATION_REQUEST, ISSUER_APPROVED, ISSUER_REJECTED, DOCUMENT_REVOKED, SECURITY_ALERT
    related_entity_type VARCHAR(50) NULL,
    related_entity_id VARCHAR(36) NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_notif_user_unread (user_id, is_read)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE audit_logs (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    actor_id VARCHAR(36) NULL,
    action VARCHAR(100) NOT NULL,
    resource_type VARCHAR(100) NOT NULL,
    resource_id VARCHAR(255) NULL,
    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    outcome VARCHAR(50) NOT NULL, -- SUCCESS, FAILURE, DENIED
    correlation_id VARCHAR(100) NULL,
    security_context_json TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_audit_actor (actor_id),
    INDEX idx_audit_action (action),
    INDEX idx_audit_resource (resource_type, resource_id),
    INDEX idx_audit_timestamp (timestamp)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE integration_configurations (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    service_name VARCHAR(100) NOT NULL UNIQUE, -- AI_ENGINE, RESEARCH_ENGINE, DIGILOCKER
    endpoint_url VARCHAR(500) NULL,
    is_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    config_json TEXT NULL,
    updated_by VARCHAR(36) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_integration_updater FOREIGN KEY (updated_by) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Initialize default disabled integration configurations
INSERT INTO integration_configurations (id, service_name, endpoint_url, is_enabled, config_json) VALUES
('b1000000-0000-0000-0000-000000000001', 'AI_ENGINE', 'http://localhost:8001', FALSE, '{"description": "Python multimodal forensic AI engine"}'),
('b1000000-0000-0000-0000-000000000002', 'RESEARCH_ENGINE', 'http://localhost:8002', FALSE, '{"description": "Internet source and reverse media research engine"}'),
('b1000000-0000-0000-0000-000000000003', 'DIGILOCKER', 'https://api.digitallocker.gov.in', FALSE, '{"description": "National Digital Locker issuer gateway"}');
