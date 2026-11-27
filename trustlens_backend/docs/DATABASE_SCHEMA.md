# TrustLens Database Schema Documentation

## 1. Migration Strategy
Database schema evolution is strictly managed by **Flyway**. Hibernate `ddl-auto` is set to `validate` in standard environments, guaranteeing that database migrations are the authoritative source of truth.

## 2. Core Tables and Migration Stages

### Stage 1: Security & Users (`V1__init_security_and_users.sql`)
- `roles`: Predefined system roles (`ROLE_USER`, `ROLE_ISSUER`, `ROLE_ADMIN`).
- `users`: Core user accounts with optimistic locking (`version`), BCrypt hash, status, lockout timestamp, and failed attempt counters.
- `user_roles`: Many-to-many junction table.
- `email_verification_tokens`: SHA-256 hashed single-use tokens with expiry timestamps.
- `password_reset_tokens`: SHA-256 hashed single-use recovery tokens.
- `user_security_events`: Historical security events (IP, user agent, event type).

### Stage 2: Organizations & Issuers (`V2__init_organizations_and_issuers.sql`)
- `organizations`: Approved or pending educational/governmental/corporate entities.
- `organization_members`: Role within organization (`ORG_ADMIN`, `ISSUER_REPRESENTATIVE`).
- `issuer_applications`: Institutional onboarding workflow with audit review trail.

### Stage 3: Storage & Assets (`V3__init_storage_and_assets.sql`)
- `digital_assets`: Root digital asset record with owner ID, MIME type, file size, SHA-256 fingerprint, visibility, and security scan status.
- `asset_versions`: Append-only version history with parent-child lineage pointers.
- `file_metadata`: Raw and structured metadata extracted via Apache Tika.

### Stage 4: Investigations & Jobs (`V4__init_investigations_and_jobs.sql`)
- `investigations`: Multi-modal analysis lifecycle separating `processing_status` from `authenticity_assessment`.
- `analysis_jobs`: Database-backed persistent job queue with retry limits and failure reasons.
- `analysis_results`: Output data and confidence info for individual jobs.
- `evidence_items`: Collected evidence categorized by source, finding, trust level, and limitations.

### Stage 5: Trusted Registry & Provenance (`V5__init_trusted_registry_and_provenance.sql`)
- `trusted_documents`: Registered official documents with cryptographic hashes and revocation status.
- `verification_requests` & `verification_results`: Verification audit trail.
- `provenance_events`: Tamper-evident hash-chained sequence of historical asset events.
- `provenance_relationships`: Directed graph relationships (`DERIVED_FROM`, `DUPLICATE_OF`).
- `document_comparisons`: Structured text diffs (added, removed, modified) and metadata comparison.
- `source_matches`: Reverse media discovery candidate matches.

### Stage 6: Reports, Notifications, Audit (`V6__init_reports_notifications_audit.sql`)
- `reports`: Generated report storage and summary pointers.
- `notifications`: User-directed in-app notifications.
- `audit_logs`: Immutable audit trail with correlation IDs.
- `integration_configurations`: Dynamic configuration for external AI and research services.
