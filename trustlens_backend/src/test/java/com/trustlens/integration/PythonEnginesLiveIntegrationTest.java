package com.trustlens.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustlens.asset.entity.AssetStatus;
import com.trustlens.asset.entity.AssetVisibility;
import com.trustlens.asset.entity.DigitalAsset;
import com.trustlens.asset.entity.FileType;
import com.trustlens.asset.repository.AssetVersionRepository;
import com.trustlens.asset.repository.DigitalAssetRepository;
import com.trustlens.asset.repository.FileMetadataRepository;
import com.trustlens.audit.repository.AuditLogRepository;
import com.trustlens.comparison.repository.DocumentComparisonRepository;
import com.trustlens.evidence.entity.EvidenceCategory;
import com.trustlens.evidence.entity.EvidenceItem;
import com.trustlens.evidence.repository.EvidenceItemRepository;
import com.trustlens.integration.ai.AiAnalysisClient;
import com.trustlens.integration.ai.dto.*;
import com.trustlens.integration.research.ResearchServiceClient;
import com.trustlens.integration.research.dto.ResearchReportDto;
import com.trustlens.integration.research.repository.SourceMatchRepository;
import com.trustlens.investigation.dto.CreateInvestigationRequest;
import com.trustlens.investigation.entity.Investigation;
import com.trustlens.investigation.entity.ProcessingStatus;
import com.trustlens.investigation.repository.InvestigationRepository;
import com.trustlens.job.entity.AnalysisJob;
import com.trustlens.job.entity.AnalysisResult;
import com.trustlens.job.entity.JobStatus;
import com.trustlens.job.repository.AnalysisJobRepository;
import com.trustlens.job.repository.AnalysisResultRepository;
import com.trustlens.job.service.AnalysisJobOrchestrator;
import com.trustlens.provenance.repository.ProvenanceEventRepository;
import com.trustlens.provenance.repository.ProvenanceRelationshipRepository;
import com.trustlens.report.dto.InvestigationReportDto;
import com.trustlens.report.service.ReportService;
import com.trustlens.security.CustomUserDetails;
import com.trustlens.storage.StorageService;
import com.trustlens.user.entity.Role;
import com.trustlens.user.entity.User;
import com.trustlens.user.entity.UserStatus;
import com.trustlens.user.repository.EmailVerificationTokenRepository;
import com.trustlens.user.repository.PasswordResetTokenRepository;
import com.trustlens.user.repository.RoleRepository;
import com.trustlens.user.repository.UserRepository;
import com.trustlens.util.CryptoUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class PythonEnginesLiveIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AiAnalysisClient aiClient;

    @Autowired
    private ResearchServiceClient researchClient;

    @Autowired
    private AnalysisJobOrchestrator jobOrchestrator;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private DigitalAssetRepository assetRepository;

    @Autowired
    private AssetVersionRepository versionRepository;

    @Autowired
    private FileMetadataRepository fileMetadataRepository;

    @Autowired
    private ProvenanceEventRepository provenanceEventRepository;

    @Autowired
    private ProvenanceRelationshipRepository provenanceRelationshipRepository;

    @Autowired
    private InvestigationRepository investigationRepository;

    @Autowired
    private AnalysisJobRepository analysisJobRepository;

    @Autowired
    private AnalysisResultRepository analysisResultRepository;

    @Autowired
    private DocumentComparisonRepository comparisonRepository;

    @Autowired
    private EvidenceItemRepository evidenceRepository;

    @Autowired
    private SourceMatchRepository sourceMatchRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private StorageService storageService;

    @Autowired
    private ReportService reportService;

    @Autowired
    private EmailVerificationTokenRepository emailTokenRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    private User testUser;
    private MockHttpSession userSession;
    private byte[] sampleImageBytes;
    private byte[] sampleImageModifiedBytes;
    private byte[] sampleDocBytes;
    private byte[] sampleVideoBytes;

    @BeforeEach
    void setUp() throws Exception {
        sourceMatchRepository.deleteAll();
        evidenceRepository.deleteAll();
        comparisonRepository.deleteAll();
        analysisResultRepository.deleteAll();
        analysisJobRepository.deleteAll();
        investigationRepository.deleteAll();
        provenanceRelationshipRepository.deleteAll();
        provenanceEventRepository.deleteAll();
        versionRepository.deleteAll();
        fileMetadataRepository.deleteAll();
        assetRepository.deleteAll();
        auditLogRepository.deleteAll();
        emailTokenRepository.deleteAll();
        passwordResetTokenRepository.deleteAll();
        userRepository.deleteAll();

        // Load real test media files from test resources
        sampleImageBytes = new ClassPathResource("media/sample_image.jpg").getInputStream().readAllBytes();
        sampleImageModifiedBytes = new ClassPathResource("media/sample_image_modified.jpg").getInputStream().readAllBytes();
        sampleDocBytes = new ClassPathResource("media/sample_doc.pdf").getInputStream().readAllBytes();
        sampleVideoBytes = new ClassPathResource("media/sample_video.mp4").getInputStream().readAllBytes();

        assertNotNull(sampleImageBytes, "Sample image bytes must not be null");
        assertNotNull(sampleDocBytes, "Sample doc bytes must not be null");
        assertNotNull(sampleVideoBytes, "Sample video bytes must not be null");

        // Seed role and test user
        Role userRole = roleRepository.findByName("ROLE_USER").orElseGet(() ->
                roleRepository.save(new Role("ROLE_USER", "Standard user")));

        testUser = new User();
        testUser.setEmail("investigator.live@trustlens.internal");
        testUser.setPasswordHash("$2a$12$e8yvGzGzGzGzGzGzGzGzG.GzGzGzGzGzGzGzGzGzGzGzGzGzGzGzG");
        testUser.setFirstName("Live");
        testUser.setLastName("Investigator");
        testUser.setStatus(UserStatus.ACTIVE);
        testUser.setRoles(Collections.singleton(userRole));
        testUser = userRepository.save(testUser);

        CustomUserDetails userDetails = new CustomUserDetails(testUser);
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                userDetails, null, userDetails.getAuthorities()
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);

        userSession = new MockHttpSession();
        userSession.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
    }

    @Test
    @DisplayName("1. Live Engine Availability Probes: Both AI and Research engines report UP")
    void testEnginesAvailability() {
        assertTrue(aiClient.isAvailable(), "AI Engine must be reachable and return 200 OK on /health");
        assertTrue(researchClient.isAvailable(), "Research Engine must be reachable and return 200 OK on /health");
    }

    @Test
    @DisplayName("2. Direct AI Image Forensics: Calls /api/v1/analyze/image with genuine JPEG")
    void testDirectAiImageForensics() {
        String computedHash = CryptoUtils.sha256Hex(sampleImageBytes);
        AiForensicReport report = aiClient.analyzeImage(
                sampleImageBytes,
                "sample_image.jpg",
                "image/jpeg",
                "asset-img-001",
                computedHash
        );

        assertNotNull(report, "AI Forensic Report must not be null");
        assertNotNull(report.analysisId(), "Report must include unique analysis ID");
        assertEquals("image/jpeg", report.fileType(), "Report file type should match image/jpeg");
        assertEquals(computedHash, report.sha256Hash(), "Report SHA-256 must match candidate image hash");
        assertNotNull(report.individualFindings(), "Individual findings must be present");
        assertFalse(report.individualFindings().isEmpty(), "Report should contain forensic technique findings");

        // Verify specific image techniques were executed
        List<String> techniques = report.forensicTechniquesExecuted();
        assertNotNull(techniques, "Techniques list must not be null");
        assertTrue(techniques.contains("file_signature_validation"), "Must include file signature validation");
        assertTrue(techniques.contains("error_level_analysis"), "Must include ELA");
        assertTrue(techniques.contains("noise_inconsistency_analysis"), "Must include noise analysis");
        assertTrue(techniques.contains("perceptual_hashing"), "Must include perceptual hashing");

        // Verify overall assessment and reference integrity
        assertNotNull(report.overallAssessment(), "Overall assessment must be present");
        assertNotNull(report.overallAssessment().verdict(), "Verdict must be present");
        assertNotNull(report.referenceIntegrityResult(), "Reference integrity result must be present");
        assertTrue(Boolean.TRUE.equals(report.referenceIntegrityResult().matchesReference()), "Candidate hash matches provided reference hash");
    }

    @Test
    @DisplayName("3. Direct AI Document Forensics: Calls /api/v1/analyze/document with genuine PDF")
    void testDirectAiDocumentForensics() {
        String computedHash = CryptoUtils.sha256Hex(sampleDocBytes);
        AiForensicReport report = aiClient.analyzeDocument(
                sampleDocBytes,
                "sample_doc.pdf",
                "application/pdf",
                "asset-doc-001",
                computedHash
        );

        assertNotNull(report, "AI Document Report must not be null");
        assertNotNull(report.analysisId(), "Report must include unique analysis ID");
        assertEquals("application/pdf", report.fileType(), "Report file type should match application/pdf");
        assertNotNull(report.extractedMetadata(), "Extracted PDF metadata must be present");
        assertTrue(report.forensicTechniquesExecuted().contains("document_structure_analysis"), "Must audit PDF document structure");
        assertTrue(report.forensicTechniquesExecuted().contains("digital_signature_presence"), "Must check digital signature presence");
        assertNotNull(report.overallAssessment(), "Overall assessment must be present");
    }

    @Test
    @DisplayName("4. Direct AI Video Forensics: Calls /api/v1/analyze/video with genuine MP4 stream")
    void testDirectAiVideoForensics() {
        AiForensicReport report = aiClient.analyzeVideo(
                sampleVideoBytes,
                "sample_video.mp4",
                "video/mp4",
                "asset-vid-001",
                null
        );

        assertNotNull(report, "AI Video Report must not be null");
        assertNotNull(report.analysisId(), "Report must include unique analysis ID");
        assertNotNull(report.overallAssessment(), "Overall assessment must be present");
        assertTrue(report.forensicTechniquesExecuted().contains("video_metadata_extraction"), "Must extract video container metadata");
    }

    @Test
    @DisplayName("5. Direct Hash Verification & Pairwise Comparison on AI Engine")
    void testDirectHashVerificationAndPairwiseComparison() {
        String trueHash = CryptoUtils.sha256Hex(sampleImageBytes);
        String mismatchHash = "0000000000000000000000000000000000000000000000000000000000000000";

        // True hash match
        AiHashVerificationResponse matchResp = aiClient.verifyHash(sampleImageBytes, "sample_image.jpg", "image/jpeg", trueHash);
        assertNotNull(matchResp);
        assertTrue(matchResp.isMatch(), "True hash must report match = true");
        assertEquals("VERIFIED_EXACT_MATCH", matchResp.provenanceStatus());

        // Mismatched hash
        AiHashVerificationResponse mismatchResp = aiClient.verifyHash(sampleImageBytes, "sample_image.jpg", "image/jpeg", mismatchHash);
        assertNotNull(mismatchResp);
        assertFalse(mismatchResp.isMatch(), "Mismatch hash must report match = false");
        assertEquals("HASH_MISMATCH", mismatchResp.provenanceStatus());

        // Image comparison
        AiImageComparisonResponse imgComp = aiClient.compareImages(
                sampleImageBytes, "sample_image.jpg", "image/jpeg",
                sampleImageModifiedBytes, "sample_image_modified.jpg", "image/jpeg"
        );
        assertNotNull(imgComp, "Image comparison response must not be null");
        assertNotNull(imgComp.visualSimilarityAssessment(), "Comparison assessment must be present");

        // Document comparison
        AiDocumentComparisonResponse docComp = aiClient.compareDocuments(
                sampleDocBytes, "sample_doc.pdf", "application/pdf",
                sampleDocBytes, "sample_doc.pdf", "application/pdf"
        );
        assertNotNull(docComp, "Document comparison response must not be null");
        assertTrue(docComp.exactHashMatch(), "Identical documents must have exactHashMatch = true");
    }

    @Test
    @DisplayName("6. Direct Research Engine Execution: Handles Text, Image, Document, and Video research")
    void testDirectResearchEngineExecution() {
        // Text research
        ResearchReportDto textReport = researchClient.researchText(
                "TrustLens cryptographic provenance verification",
                "Audit Baseline",
                "asset-txt-001",
                5
        );
        assertNotNull(textReport, "Text research report must not be null");
        assertNotNull(textReport.researchId(), "Research report must contain research ID");
        assertNotNull(textReport.overallAssessment(), "Overall assessment must be present");
        assertNotNull(textReport.providerAvailability(), "Provider availability map must be reported");

        // Image research with consent
        ResearchReportDto imgReport = researchClient.researchImage(
                sampleImageBytes,
                "sample_image.jpg",
                "image/jpeg",
                "asset-img-001",
                "Image Provenance Search",
                null,
                null,
                null,
                5
        );
        assertNotNull(imgReport, "Image research report must not be null");
        assertNotNull(imgReport.researchId());

        // Document research with user consent
        ResearchReportDto docReport = researchClient.researchDocument(
                sampleDocBytes,
                "sample_doc.pdf",
                "application/pdf",
                "asset-doc-001",
                "Contract Authenticity Search",
                null,
                null,
                null,
                true,
                5
        );
        assertNotNull(docReport, "Document research report must not be null");
        assertNotNull(docReport.researchId());
    }

    @Test
    @DisplayName("7. Full End-to-End Investigation Lifecycle with Live Python Engines and Report Export")
    void testFullEndToEndInvestigationWithLiveEngines() throws Exception {
        // Step 1: Upload real JPEG asset via REST API
        MockMultipartFile multipartFile = new MockMultipartFile(
                "file",
                "evidence_sample.jpg",
                "image/jpeg",
                sampleImageBytes
        );

        MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/assets")
                        .file(multipartFile)
                        .param("visibility", "PRIVATE")
                        .session(userSession)
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.id", notNullValue()))
                .andExpect(jsonPath("$.data.sha256Hash", is(CryptoUtils.sha256Hex(sampleImageBytes))))
                .andReturn();

        String assetId = objectMapper.readTree(uploadResult.getResponse().getContentAsString())
                .path("data").path("id").asText();

        // Step 2: Create an Investigation for this Image asset
        CreateInvestigationRequest invRequest = new CreateInvestigationRequest(
                assetId,
                "Live Forensic & Web Provenance Audit of Evidence Sample",
                FileType.IMAGE,
                null,
                "Verify sensor noise, error levels, and discover external web matches",
                null,
                null
        );

        MvcResult createInvResult = mockMvc.perform(post("/api/v1/investigations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invRequest))
                        .session(userSession)
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.id", notNullValue()))
                .andExpect(jsonPath("$.data.assetId", is(assetId)))
                .andReturn();

        String investigationId = objectMapper.readTree(createInvResult.getResponse().getContentAsString())
                .path("data").path("id").asText();

        // Step 3: Execute all queued analysis jobs against live engines synchronously
        List<AnalysisJob> queuedJobs = analysisJobRepository.findByInvestigationIdOrderByCreatedAtAsc(investigationId);
        assertFalse(queuedJobs.isEmpty(), "Queued jobs must be created for investigation");

        for (AnalysisJob job : queuedJobs) {
            jobOrchestrator.executeSingleJob(job);
        }

        // Step 4: Verify Analysis Results & Evidence persistence in MySQL / DB
        List<AnalysisResult> results = analysisResultRepository.findByInvestigationIdOrderByCreatedAtAsc(investigationId);
        assertFalse(results.isEmpty(), "Analysis results must be persisted");
        for (AnalysisResult res : results) {
            assertTrue(List.of("SUCCESS", "SKIPPED").contains(res.getResultStatus()),
                    "Analysis result status must be SUCCESS or SKIPPED: " + res.getResultStatus());
            assertNotNull(res.getResultDataJson(), "Result JSON must not be null");
        }

        List<EvidenceItem> evidenceItems = evidenceRepository.findByInvestigationIdOrderByCreatedAtAsc(investigationId);
        assertFalse(evidenceItems.isEmpty(), "Forensic and provenance evidence items must be stored");

        boolean hasForensicEvidence = evidenceItems.stream()
                .anyMatch(e -> e.getCategory() == EvidenceCategory.FORENSIC);
        assertTrue(hasForensicEvidence, "Investigation must record FORENSIC category evidence items");

        // Step 5: Verify Investigation status completed
        Investigation updatedInv = investigationRepository.findById(investigationId).orElseThrow();
        assertEquals(ProcessingStatus.COMPLETED, updatedInv.getProcessingStatus(),
                "Investigation should be COMPLETED after all jobs succeed");

        // Step 6: Verify Investigation Status API endpoint
        mockMvc.perform(get("/api/v1/investigations/" + investigationId + "/status")
                        .session(userSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.processingStatus", is("COMPLETED")))
                .andExpect(jsonPath("$.data.completedJobs", greaterThan(0)));

        // Step 7: Verify Evidence Items API endpoint
        mockMvc.perform(get("/api/v1/investigations/" + investigationId + "/evidence")
                        .session(userSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", hasSize(greaterThan(0))));

        // Step 8: Verify Full Investigation Report JSON API endpoint
        mockMvc.perform(get("/api/v1/reports/" + investigationId)
                        .session(userSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.investigation.id", is(investigationId)))
                .andExpect(jsonPath("$.data.submittedFilename", is("evidence_sample.jpg")))
                .andExpect(jsonPath("$.data.evidenceItems", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.data.analysisResults", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.data.limitations", hasSize(greaterThan(0))));

        // Step 9: Verify Report PDF Download API endpoint
        MvcResult pdfResult = mockMvc.perform(get("/api/v1/reports/" + investigationId + "/download?format=pdf")
                        .session(userSession))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(header().string("Content-Disposition", containsString("attachment; filename=\"TrustLens-Report-" + investigationId + ".pdf\"")))
                .andReturn();

        byte[] pdfBytes = pdfResult.getResponse().getContentAsByteArray();
        assertNotNull(pdfBytes, "PDF report binary must not be null");
        assertTrue(pdfBytes.length > 100, "PDF report must have meaningful length");
        String pdfHeader = new String(pdfBytes, 0, Math.min(pdfBytes.length, 5), StandardCharsets.US_ASCII);
        assertEquals("%PDF-", pdfHeader, "Downloaded file must start with valid PDF magic bytes '%PDF-'");

        // Step 10: Verify Report JSON Download API endpoint
        mockMvc.perform(get("/api/v1/reports/" + investigationId + "/download?format=json")
                        .session(userSession))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/json"))
                .andExpect(jsonPath("$.reportId", notNullValue()))
                .andExpect(jsonPath("$.investigation.id", is(investigationId)));
    }
}
