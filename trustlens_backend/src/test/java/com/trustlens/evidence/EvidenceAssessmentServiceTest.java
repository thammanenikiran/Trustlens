package com.trustlens.evidence;

import com.trustlens.evidence.entity.EvidenceCategory;
import com.trustlens.evidence.entity.EvidenceItem;
import com.trustlens.evidence.entity.ReferenceTrustLevel;
import com.trustlens.evidence.repository.EvidenceItemRepository;
import com.trustlens.evidence.service.EvidenceAssessmentService;
import com.trustlens.investigation.entity.AuthenticityAssessment;
import com.trustlens.investigation.entity.Investigation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EvidenceAssessmentServiceTest {

    @Mock
    private EvidenceItemRepository evidenceRepository;

    private EvidenceAssessmentService assessmentService;

    @BeforeEach
    void setUp() {
        assessmentService = new EvidenceAssessmentService(evidenceRepository);
    }

    @Test
    @DisplayName("Should assess VERIFIED_PROVENANCE when authoritative issuer match exists")
    void shouldAssessVerifiedProvenanceForAuthoritativeIssuer() {
        Investigation inv = new Investigation();
        inv.setId("inv-1");

        EvidenceItem item = new EvidenceItem();
        item.setCategory(EvidenceCategory.CRYPTOGRAPHIC);
        item.setReferenceTrustLevel(ReferenceTrustLevel.AUTHORITATIVE_ISSUER);
        item.setVerificationStatus("VERIFIED");

        when(evidenceRepository.findByInvestigationIdOrderByCreatedAtAsc("inv-1"))
                .thenReturn(List.of(item));

        var result = assessmentService.evaluate(inv);

        assertEquals(AuthenticityAssessment.VERIFIED_PROVENANCE, result.assessment());
    }

    @Test
    @DisplayName("Should assess POTENTIALLY_MANIPULATED when document comparison reveals differences")
    void shouldAssessPotentiallyManipulatedOnDifferences() {
        Investigation inv = new Investigation();
        inv.setId("inv-2");

        EvidenceItem item = new EvidenceItem();
        item.setCategory(EvidenceCategory.REFERENCE_COMPARISON);
        item.setReferenceTrustLevel(ReferenceTrustLevel.UNTRUSTED_USER);
        item.setVerificationStatus("CONFLICT");

        when(evidenceRepository.findByInvestigationIdOrderByCreatedAtAsc("inv-2"))
                .thenReturn(List.of(item));

        var result = assessmentService.evaluate(inv);

        assertEquals(AuthenticityAssessment.POTENTIALLY_MANIPULATED, result.assessment());
    }

    @Test
    @DisplayName("Should assess UNVERIFIED when no external reference exists")
    void shouldAssessUnverifiedWhenNoReference() {
        Investigation inv = new Investigation();
        inv.setId("inv-3");

        when(evidenceRepository.findByInvestigationIdOrderByCreatedAtAsc("inv-3"))
                .thenReturn(Collections.emptyList());

        var result = assessmentService.evaluate(inv);

        assertEquals(AuthenticityAssessment.UNVERIFIED, result.assessment());
    }
}
