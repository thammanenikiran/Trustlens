package com.trustlens.investigation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustlens.asset.entity.AssetStatus;
import com.trustlens.asset.entity.AssetVersion;
import com.trustlens.asset.entity.AssetVisibility;
import com.trustlens.asset.entity.DigitalAsset;
import com.trustlens.asset.entity.FileType;
import com.trustlens.asset.repository.AssetVersionRepository;
import com.trustlens.asset.repository.DigitalAssetRepository;
import com.trustlens.asset.repository.FileMetadataRepository;
import com.trustlens.audit.repository.AuditLogRepository;
import com.trustlens.comparison.repository.DocumentComparisonRepository;
import com.trustlens.evidence.repository.EvidenceItemRepository;
import com.trustlens.investigation.dto.CreateInvestigationRequest;
import com.trustlens.investigation.repository.InvestigationRepository;
import com.trustlens.job.repository.AnalysisJobRepository;
import com.trustlens.job.repository.AnalysisResultRepository;
import com.trustlens.provenance.entity.ProvenanceEventType;
import com.trustlens.provenance.repository.ProvenanceEventRepository;
import com.trustlens.provenance.repository.ProvenanceRelationshipRepository;
import com.trustlens.provenance.service.ProvenanceService;
import com.trustlens.security.CustomUserDetails;
import com.trustlens.storage.StorageService;
import com.trustlens.storage.StoredFileMetadata;
import com.trustlens.user.entity.Role;
import com.trustlens.user.entity.User;
import com.trustlens.user.entity.UserStatus;
import com.trustlens.user.repository.EmailVerificationTokenRepository;
import com.trustlens.user.repository.PasswordResetTokenRepository;
import com.trustlens.user.repository.RoleRepository;
import com.trustlens.user.repository.UserRepository;
import com.trustlens.verification.controller.VerificationController.DirectVerifyRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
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

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Set;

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
class EndToEndWorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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
    private AuditLogRepository auditLogRepository;

    @Autowired
    private StorageService storageService;

    @Autowired
    private ProvenanceService provenanceService;

    @Autowired
    private EmailVerificationTokenRepository emailTokenRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    private User standardUser;
    private User adminUser;
    private MockHttpSession userSession;
    private MockHttpSession adminSession;
    private DigitalAsset sampleAsset;

    @BeforeEach
    void setUp() {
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

        Role userRole = roleRepository.findByName("ROLE_USER").orElseGet(() ->
                roleRepository.save(new Role("ROLE_USER", "Standard user")));
        Role adminRole = roleRepository.findByName("ROLE_ADMIN").orElseGet(() ->
                roleRepository.save(new Role("ROLE_ADMIN", "System administrator")));

        // Standard user
        standardUser = new User();
        standardUser.setEmail("investigator@trustlens.internal");
        standardUser.setPasswordHash("$2a$12$e8yvGzGzGzGzGzGzGzGzG.GzGzGzGzGzGzGzGzGzGzGzGzGzGzGzG");
        standardUser.setFirstName("Alex");
        standardUser.setLastName("Forensics");
        standardUser.setStatus(UserStatus.ACTIVE);
        standardUser.setRoles(Collections.singleton(userRole));
        standardUser = userRepository.save(standardUser);

        // Admin user
        adminUser = new User();
        adminUser.setEmail("chief_admin@trustlens.internal");
        adminUser.setPasswordHash("$2a$12$e8yvGzGzGzGzGzGzGzGzG.GzGzGzGzGzGzGzGzGzGzGzGzGzGzGzG");
        adminUser.setFirstName("Chief");
        adminUser.setLastName("SecurityAdmin");
        adminUser.setStatus(UserStatus.ACTIVE);
        adminUser.setRoles(Set.of(userRole, adminRole));
        adminUser = userRepository.save(adminUser);

        // User session
        CustomUserDetails userDetails = new CustomUserDetails(standardUser);
        UsernamePasswordAuthenticationToken userAuth = new UsernamePasswordAuthenticationToken(
                userDetails, null, userDetails.getAuthorities()
        );
        SecurityContext userContext = SecurityContextHolder.createEmptyContext();
        userContext.setAuthentication(userAuth);
        userSession = new MockHttpSession();
        userSession.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, userContext);

        // Admin session
        CustomUserDetails adminDetails = new CustomUserDetails(adminUser);
        UsernamePasswordAuthenticationToken adminAuth = new UsernamePasswordAuthenticationToken(
                adminDetails, null, adminDetails.getAuthorities()
        );
        SecurityContext adminContext = SecurityContextHolder.createEmptyContext();
        adminContext.setAuthentication(adminAuth);
        adminSession = new MockHttpSession();
        adminSession.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, adminContext);

        // Upload a baseline asset to storage and database
        byte[] content = "%PDF-1.4\n%TrustLens Investigation Sample\n%%EOF".getBytes(StandardCharsets.UTF_8);
        StoredFileMetadata stored = storageService.store(
                new ByteArrayInputStream(content),
                "case_file.pdf",
                "application/pdf",
                content.length
        );

        sampleAsset = new DigitalAsset();
        sampleAsset.setOwnerId(standardUser.getId());
        sampleAsset.setOriginalFilename("case_file.pdf");
        sampleAsset.setStorageKey(stored.storageKey());
        sampleAsset.setFileType(com.trustlens.asset.entity.FileType.DOCUMENT);
        sampleAsset.setMimeType("application/pdf");
        sampleAsset.setFileSize(stored.size());
        sampleAsset.setSha256Hash(stored.sha256Hash());
        sampleAsset.setVisibility(AssetVisibility.PRIVATE);
        sampleAsset.setStatus(AssetStatus.ACTIVE);
        sampleAsset.setCurrentVersionNumber(1);
        sampleAsset = assetRepository.save(sampleAsset);

        AssetVersion v1 = new AssetVersion();
        v1.setAsset(sampleAsset);
        v1.setVersionNumber(1);
        v1.setStorageKey(stored.storageKey());
        v1.setOriginalFilename("case_file.pdf");
        v1.setFileSize(stored.size());
        v1.setSha256Hash(stored.sha256Hash());
        v1.setMimeType("application/pdf");
        v1.setChangeSummary("Initial asset registration");
        v1.setCreatedBy(standardUser.getId());
        v1 = versionRepository.save(v1);

        provenanceService.recordEvent(
                sampleAsset.getId(),
                v1.getId(),
                standardUser.getId(),
                ProvenanceEventType.ASSET_REGISTERED,
                "Case file baseline registration",
                null,
                sampleAsset.getSha256Hash(),
                null
        );
    }

    @Test
    @DisplayName("1. Full Investigation Lifecycle: Create, list, track status, and view evidence")
    void testInvestigationLifecycle() throws Exception {
        CreateInvestigationRequest request = new CreateInvestigationRequest(
                sampleAsset.getId(),
                "Tampering check on suspicious contract",
                FileType.DOCUMENT,
                null,
                "Verify if the digital signatures or hashes have been altered",
                null,
                null
        );

        // Create investigation
        MvcResult createResult = mockMvc.perform(post("/api/v1/investigations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .session(userSession)
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.id", notNullValue()))
                .andExpect(jsonPath("$.data.assetId", is(sampleAsset.getId())))
                .andExpect(jsonPath("$.data.title", is("Tampering check on suspicious contract")))
                .andReturn();

        String investigationId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .path("data").path("id").asText();

        // Get details
        mockMvc.perform(get("/api/v1/investigations/" + investigationId)
                        .session(userSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id", is(investigationId)))
                .andExpect(jsonPath("$.data.title", is("Tampering check on suspicious contract")));

        // Track status
        mockMvc.perform(get("/api/v1/investigations/" + investigationId + "/status")
                        .session(userSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.investigationId", is(investigationId)))
                .andExpect(jsonPath("$.data.processingStatus", notNullValue()));

        // Query evidence items
        mockMvc.perform(get("/api/v1/investigations/" + investigationId + "/evidence")
                        .session(userSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)));
    }

    @Test
    @DisplayName("2. Independent SHA-256 Hash Verification")
    void testStandaloneHashVerification() throws Exception {
        DirectVerifyRequest verifyRequest = new DirectVerifyRequest(sampleAsset.getId(), null);

        mockMvc.perform(post("/api/v1/verification/hash")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(verifyRequest))
                        .session(userSession)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.submittedHash", is(sampleAsset.getSha256Hash())))
                .andExpect(jsonPath("$.data.summary", notNullValue()));
    }

    @Test
    @DisplayName("3. Asset Version Management: Register new version and retrieve history")
    void testAssetVersionManagement() throws Exception {
        MockMultipartFile v2File = new MockMultipartFile(
                "file",
                "case_file_v2.pdf",
                "application/pdf",
                "%PDF-1.4\n%Version 2 updated content\n%%EOF".getBytes(StandardCharsets.UTF_8)
        );

        // Upload version 2
        mockMvc.perform(multipart("/api/v1/assets/" + sampleAsset.getId() + "/versions")
                        .file(v2File)
                        .param("changeSummary", "Signed and added appendix B")
                        .session(userSession)
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.currentVersionNumber", is(2)));

        // Retrieve version history
        mockMvc.perform(get("/api/v1/assets/" + sampleAsset.getId() + "/versions")
                        .session(userSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", hasSize(2)));
    }

    @Test
    @DisplayName("4. Provenance History and Tamper-Evident Hash Chain Validation")
    void testProvenanceTimelineAndValidation() throws Exception {
        // Timeline retrieval
        mockMvc.perform(get("/api/v1/provenance/" + sampleAsset.getId())
                        .session(userSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)));

        // Hash chain cryptographic validation
        mockMvc.perform(get("/api/v1/provenance/" + sampleAsset.getId() + "/validate")
                        .session(userSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.isValid", is(true)));
    }

    @Test
    @DisplayName("5. Administrator Authorization and Audit Logging")
    void testAdminAuthorizationAndAuditLogs() throws Exception {
        // Standard user attempt to access admin stats -> 403 Forbidden
        mockMvc.perform(get("/api/v1/admin/stats")
                        .session(userSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("Access denied")));

        // Admin user accesses admin stats -> 200 OK
        mockMvc.perform(get("/api/v1/admin/stats")
                        .session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.totalUsers", notNullValue()))
                .andExpect(jsonPath("$.data.totalAssets", notNullValue()));

        // Admin queries audit logs -> 200 OK
        mockMvc.perform(get("/api/v1/admin/audit-logs")
                        .session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)));
    }
}
