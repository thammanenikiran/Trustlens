package com.trustlens.evidence.service;

import com.trustlens.evidence.entity.EvidenceCategory;
import com.trustlens.evidence.entity.EvidenceItem;
import com.trustlens.evidence.entity.ReferenceTrustLevel;
import com.trustlens.evidence.repository.EvidenceItemRepository;
import com.trustlens.investigation.entity.AuthenticityAssessment;
import com.trustlens.investigation.entity.Investigation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EvidenceAssessmentService {

    private static final Logger log = LoggerFactory.getLogger(EvidenceAssessmentService.class);

    private final EvidenceItemRepository evidenceRepository;

    public EvidenceAssessmentService(EvidenceItemRepository evidenceRepository) {
        this.evidenceRepository = evidenceRepository;
    }

    public record AssessmentResult(
            AuthenticityAssessment assessment,
            String assessmentSummary
    ) {}

    public AssessmentResult evaluate(Investigation investigation) {
        List<EvidenceItem> items = evidenceRepository.findByInvestigationIdOrderByCreatedAtAsc(investigation.getId());

        if (items.isEmpty()) {
            return new AssessmentResult(AuthenticityAssessment.UNVERIFIED, "No forensic or cryptographic evidence items have been collected yet.");
        }

        boolean hasAuthoritativeIssuer = false;
        boolean hasCryptographicIntegrity = false;
        boolean hasCryptographicConflict = false;
        boolean hasComparisonDifferences = false;
        boolean hasProvenTamper = false;
        boolean hasForensicTamper = false;
        boolean hasResearchConflict = false;

        for (EvidenceItem item : items) {
            if (item.getReferenceTrustLevel() == ReferenceTrustLevel.AUTHORITATIVE_ISSUER && "VERIFIED".equalsIgnoreCase(item.getVerificationStatus())) {
                hasAuthoritativeIssuer = true;
            }
            if (item.getCategory() == EvidenceCategory.CRYPTOGRAPHIC) {
                if ("VERIFIED".equalsIgnoreCase(item.getVerificationStatus())) {
                    hasCryptographicIntegrity = true;
                } else if ("CONFLICT".equalsIgnoreCase(item.getVerificationStatus())) {
                    hasCryptographicConflict = true;
                }
            }
            if (item.getCategory() == EvidenceCategory.REFERENCE_COMPARISON && "CONFLICT".equalsIgnoreCase(item.getVerificationStatus())) {
                hasComparisonDifferences = true;
            }
            if (item.getCategory() == EvidenceCategory.PROVENANCE && "CONFLICT".equalsIgnoreCase(item.getVerificationStatus())) {
                hasProvenTamper = true;
            }
            if (item.getCategory() == EvidenceCategory.FORENSIC && "CONFLICT".equalsIgnoreCase(item.getVerificationStatus())) {
                hasForensicTamper = true;
            }
            if (item.getCategory() == EvidenceCategory.INTERNET_SOURCE && "CONFLICT".equalsIgnoreCase(item.getVerificationStatus())) {
                hasResearchConflict = true;
            }
        }

        // Deterministic rule evaluation
        if (hasAuthoritativeIssuer) {
            return new AssessmentResult(
                    AuthenticityAssessment.VERIFIED_PROVENANCE,
                    "Cryptographic evidence directly matches an authoritative record registered by an approved institutional issuer."
            );
        }

        if (hasProvenTamper) {
            return new AssessmentResult(
                    AuthenticityAssessment.INTEGRITY_MISMATCH,
                    "Provenance verification failed: Cryptographic hash chain reflects tampering or sequence corruption."
            );
        }

        if (hasForensicTamper) {
            return new AssessmentResult(
                    AuthenticityAssessment.POTENTIALLY_MANIPULATED,
                    "Forensic analysis detected structural, noise, or error-level anomalies indicating media manipulation."
            );
        }

        if (hasComparisonDifferences || hasCryptographicConflict) {
            return new AssessmentResult(
                    AuthenticityAssessment.POTENTIALLY_MANIPULATED,
                    "Significant content divergence or signature conflict detected when compared to candidate reference."
            );
        }

        if (hasResearchConflict) {
            return new AssessmentResult(
                    AuthenticityAssessment.POTENTIALLY_MISLEADING,
                    "Internet research detected conflicting publications, out-of-context claims, or mismatched temporal metadata."
            );
        }

        if (hasCryptographicIntegrity && !hasComparisonDifferences) {
            return new AssessmentResult(
                    AuthenticityAssessment.INTEGRITY_VERIFIED,
                    "File cryptographic integrity and signatures verified against submitted reference."
            );
        }

        // If only metadata or standalone hashes are present without external anchor
        return new AssessmentResult(
                AuthenticityAssessment.UNVERIFIED,
                "File metadata and hash extracted, but no authoritative reference or institutional record exists in registry to verify claims."
        );
    }
}
