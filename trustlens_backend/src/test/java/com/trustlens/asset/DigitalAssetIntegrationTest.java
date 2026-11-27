package com.trustlens.asset;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustlens.asset.dto.DigitalAssetResponse;
import com.trustlens.asset.entity.AssetStatus;
import com.trustlens.asset.entity.AssetVersion;
import com.trustlens.asset.entity.AssetVisibility;
import com.trustlens.asset.entity.DigitalAsset;
import com.trustlens.asset.repository.AssetVersionRepository;
import com.trustlens.asset.repository.DigitalAssetRepository;
import com.trustlens.provenance.entity.ProvenanceEvent;
import com.trustlens.provenance.entity.ProvenanceEventType;
import com.trustlens.provenance.repository.ProvenanceEventRepository;
import com.trustlens.security.CustomUserDetails;
import com.trustlens.storage.StorageService;
import com.trustlens.user.entity.Role;
import com.trustlens.user.entity.User;
import com.trustlens.user.entity.UserStatus;
import com.trustlens.user.repository.EmailVerificationTokenRepository;
import com.trustlens.user.repository.PasswordResetTokenRepository;
import com.trustlens.user.repository.RoleRepository;
import com.trustlens.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DigitalAssetIntegrationTest {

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
    private ProvenanceEventRepository provenanceEventRepository;

    @Autowired
    private StorageService storageService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EmailVerificationTokenRepository emailTokenRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    private User testUserA;
    private User testUserB;
    private MockHttpSession sessionA;
    private MockHttpSession sessionB;

    @BeforeEach
    void setUp() {
        provenanceEventRepository.deleteAll();
        versionRepository.deleteAll();
        assetRepository.deleteAll();
        emailTokenRepository.deleteAll();
        passwordResetTokenRepository.deleteAll();
        userRepository.deleteAll();

        Role userRole = roleRepository.findByName("ROLE_USER").orElseGet(() ->
                roleRepository.save(new Role("ROLE_USER", "Standard user")));

        // Create User A
        testUserA = new User();
        testUserA.setEmail("usera@trustlens.internal");
        testUserA.setPasswordHash("$2a$12$e8yvGzGzGzGzGzGzGzGzG.GzGzGzGzGzGzGzGzGzGzGzGzGzGzGzG");
        testUserA.setFirstName("Alice");
        testUserA.setLastName("Owner");
        testUserA.setStatus(UserStatus.ACTIVE);
        testUserA.setRoles(Collections.singleton(userRole));
        testUserA = userRepository.save(testUserA);

        // Create User B
        testUserB = new User();
        testUserB.setEmail("userb@trustlens.internal");
        testUserB.setPasswordHash("$2a$12$e8yvGzGzGzGzGzGzGzGzG.GzGzGzGzGzGzGzGzGzGzGzGzGzGzGzG");
        testUserB.setFirstName("Bob");
        testUserB.setLastName("Attacker");
        testUserB.setStatus(UserStatus.ACTIVE);
        testUserB.setRoles(Collections.singleton(userRole));
        testUserB = userRepository.save(testUserB);

        // Prepare MockHttpSession for User A
        CustomUserDetails userDetailsA = new CustomUserDetails(testUserA);
        UsernamePasswordAuthenticationToken authA = new UsernamePasswordAuthenticationToken(
                userDetailsA, null, userDetailsA.getAuthorities()
        );
        SecurityContext contextA = SecurityContextHolder.createEmptyContext();
        contextA.setAuthentication(authA);
        sessionA = new MockHttpSession();
        sessionA.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, contextA);

        // Prepare MockHttpSession for User B
        CustomUserDetails userDetailsB = new CustomUserDetails(testUserB);
        UsernamePasswordAuthenticationToken authB = new UsernamePasswordAuthenticationToken(
                userDetailsB, null, userDetailsB.getAuthorities()
        );
        SecurityContext contextB = SecurityContextHolder.createEmptyContext();
        contextB.setAuthentication(authB);
        sessionB = new MockHttpSession();
        sessionB.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, contextB);
    }

    @Test
    @DisplayName("1. Authenticated normal user uploads personal PDF asset without organizationId - Success")
    void testUploadPersonalPdfAssetSuccess() throws Exception {
        byte[] fileContent = "%PDF-1.4\n1 0 obj\n<< /Title (Confidential Document) >>\nendobj\ntrailer\n<< >>\n%%EOF".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "evidence_sample.pdf",
                "application/pdf",
                fileContent
        );

        MvcResult result = mockMvc.perform(multipart("/api/v1/assets")
                        .file(file)
                        .param("visibility", "PRIVATE")
                        .session(sessionA)
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", containsString("Asset uploaded and registered successfully")))
                .andExpect(jsonPath("$.data.id", notNullValue()))
                .andExpect(jsonPath("$.data.originalFilename", is("evidence_sample.pdf")))
                .andExpect(jsonPath("$.data.fileType", is("DOCUMENT")))
                .andExpect(jsonPath("$.data.mimeType", is("application/pdf")))
                .andExpect(jsonPath("$.data.sha256Hash", notNullValue()))
                .andExpect(jsonPath("$.data.visibility", is("PRIVATE")))
                .andExpect(jsonPath("$.data.organizationId", nullValue()))
                .andExpect(jsonPath("$.data.status", is("ACTIVE")))
                .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        String assetId = objectMapper.readTree(responseBody).path("data").path("id").asText();
        String sha256 = objectMapper.readTree(responseBody).path("data").path("sha256Hash").asText();

        // 1. Verify DigitalAsset record persisted in MySQL/DB
        Optional<DigitalAsset> assetOpt = assetRepository.findById(assetId);
        assertTrue(assetOpt.isPresent(), "Digital asset must be persisted in database");
        DigitalAsset asset = assetOpt.get();
        assertEquals(testUserA.getId(), asset.getOwnerId(), "Owner ID must match User A");
        assertNull(asset.getOrganizationId(), "Organization ID must be null for personal asset");
        assertEquals(AssetVisibility.PRIVATE, asset.getVisibility());
        assertEquals(AssetStatus.ACTIVE, asset.getStatus());
        assertEquals(sha256, asset.getSha256Hash());
        assertNotNull(asset.getStorageKey(), "Storage key must be generated");

        // 2. Verify AssetVersion record persisted
        List<AssetVersion> versions = versionRepository.findByAssetIdOrderByVersionNumberDesc(assetId);
        assertEquals(1, versions.size(), "Should have exactly 1 version record");
        AssetVersion version1 = versions.get(0);
        assertEquals(1, version1.getVersionNumber());
        assertEquals(asset.getStorageKey(), version1.getStorageKey());
        assertEquals(testUserA.getId(), version1.getCreatedBy());

        // 3. Verify file stored in storage service
        Resource storedResource = storageService.retrieveAsResource(asset.getStorageKey());
        assertTrue(storedResource.exists(), "Stored resource binary must exist");
        try (InputStream is = storedResource.getInputStream()) {
            byte[] storedBytes = is.readAllBytes();
            assertArrayEquals(fileContent, storedBytes, "Binary content must match original upload");
        }

        // 4. Verify Provenance events created
        List<ProvenanceEvent> events = provenanceEventRepository.findByAssetIdOrderBySequenceNumberAsc(assetId);
        assertFalse(events.isEmpty(), "Provenance events must be recorded");
        assertTrue(events.stream().anyMatch(e -> e.getEventType() == ProvenanceEventType.ASSET_REGISTERED),
                "ASSET_REGISTERED provenance event must exist");
        assertTrue(events.stream().anyMatch(e -> e.getEventType() == ProvenanceEventType.FILE_UPLOADED),
                "FILE_UPLOADED provenance event must exist");
    }

    @Test
    @DisplayName("2. Upload real PNG image format - Success")
    void testUploadPngAssetSuccess() throws Exception {
        byte[] pngContent = new byte[] {
                (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D,
                0x49, 0x48, 0x44, 0x52, 0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
                0x08, 0x06, 0x00, 0x00, 0x00, 0x1F, 0x15, (byte) 0xC4, (byte) 0x89, 0x00, 0x00,
                0x00, 0x0A, 0x49, 0x44, 0x41, 0x54, 0x78, (byte) 0x9C, 0x63, 0x00, 0x01,
                0x00, 0x00, 0x05, 0x00, 0x01, 0x0D, 0x0A, 0x2D, (byte) 0xB4, 0x00, 0x00,
                0x00, 0x00, 0x49, 0x45, 0x4E, 0x44, (byte) 0xAE, 0x42, 0x60, (byte) 0x82
        };

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "evidence_photo.png",
                "image/png",
                pngContent
        );

        mockMvc.perform(multipart("/api/v1/assets")
                        .file(file)
                        .param("visibility", "PRIVATE")
                        .session(sessionA)
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.originalFilename", is("evidence_photo.png")))
                .andExpect(jsonPath("$.data.fileType", is("IMAGE")))
                .andExpect(jsonPath("$.data.mimeType", is("image/png")))
                .andExpect(jsonPath("$.data.sha256Hash", notNullValue()));
    }

    @Test
    @DisplayName("3. Upload real JPG image format - Success")
    void testUploadJpgAssetSuccess() throws Exception {
        byte[] jpgContent = new byte[] {
                (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10, 0x4A, 0x46,
                0x49, 0x46, 0x00, 0x01, 0x01, 0x01, 0x00, 0x60, 0x00, 0x60, 0x00, 0x00,
                (byte) 0xFF, (byte) 0xDB, 0x00, 0x43, 0x00, 0x08, 0x06, 0x06, 0x07, 0x06,
                0x05, 0x08, 0x07, 0x07, 0x07, 0x09, 0x09, 0x08, 0x0A, 0x0C, 0x14, 0x0D,
                (byte) 0xFF, (byte) 0xC0, 0x00, 0x0B, 0x08, 0x00, 0x01, 0x00, 0x01, 0x01,
                0x01, 0x11, 0x00, (byte) 0xFF, (byte) 0xC4, 0x00, 0x1F, 0x00, 0x00, 0x01,
                (byte) 0xFF, (byte) 0xDA, 0x00, 0x08, 0x01, 0x01, 0x00, 0x00, 0x3F, 0x00,
                (byte) 0xFF, (byte) 0xD9
        };

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "scene_capture.jpg",
                "image/jpeg",
                jpgContent
        );

        mockMvc.perform(multipart("/api/v1/assets")
                        .file(file)
                        .param("visibility", "PRIVATE")
                        .session(sessionA)
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.originalFilename", is("scene_capture.jpg")))
                .andExpect(jsonPath("$.data.fileType", is("IMAGE")))
                .andExpect(jsonPath("$.data.mimeType", is("image/jpeg")));
    }

    @Test
    @DisplayName("4. Upload real MP4 video format - Success")
    void testUploadMp4AssetSuccess() throws Exception {
        byte[] mp4Content = new byte[] {
                0x00, 0x00, 0x00, 0x20, 0x66, 0x74, 0x79, 0x70, 0x69, 0x73, 0x6F, 0x6D,
                0x00, 0x00, 0x02, 0x00, 0x69, 0x73, 0x6F, 0x6D, 0x69, 0x73, 0x6F, 0x32,
                0x61, 0x76, 0x63, 0x31, 0x6D, 0x70, 0x34, 0x31, 0x00, 0x00, 0x00, 0x08,
                0x66, 0x72, 0x65, 0x65
        };

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "cctv_footage.mp4",
                "video/mp4",
                mp4Content
        );

        mockMvc.perform(multipart("/api/v1/assets")
                        .file(file)
                        .param("visibility", "PRIVATE")
                        .session(sessionA)
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.originalFilename", is("cctv_footage.mp4")))
                .andExpect(jsonPath("$.data.fileType", is("VIDEO")))
                .andExpect(jsonPath("$.data.mimeType", is("video/mp4")));
    }

    @Test
    @DisplayName("5. Upload rejected with 401 Unauthorized when unauthenticated")
    void testUploadUnauthenticatedFails() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                "application/pdf",
                "%PDF-1.4 header %%EOF".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/v1/assets")
                        .file(file)
                        .param("visibility", "PRIVATE")
                        .with(csrf()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("Authentication required")));
    }

    @Test
    @DisplayName("6. Upload rejected with 403 Forbidden when CSRF token is missing")
    void testUploadMissingCsrfFails() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                "application/pdf",
                "%PDF-1.4 header %%EOF".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/v1/assets")
                        .file(file)
                        .param("visibility", "PRIVATE")
                        .session(sessionA))
                // Without .with(csrf()) - CSRF token is missing
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Access denied: Insufficient privileges")));
    }

    @Test
    @DisplayName("7. IDOR Protection: User B cannot access or download User A's private asset")
    void testCrossUserAccessForbidden() throws Exception {
        // Step 1: User A uploads a private asset
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "confidential_audit.pdf",
                "application/pdf",
                "%PDF-1.4 sensitive content %%EOF".getBytes(StandardCharsets.UTF_8)
        );

        MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/assets")
                        .file(file)
                        .param("visibility", "PRIVATE")
                        .session(sessionA)
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andReturn();

        String assetId = objectMapper.readTree(uploadResult.getResponse().getContentAsString())
                .path("data").path("id").asText();

        // Step 2: User A can access their own asset
        mockMvc.perform(get("/api/v1/assets/" + assetId)
                        .session(sessionA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id", is(assetId)));

        // Step 3: User B attempts to access User A's private asset -> 403 Forbidden
        mockMvc.perform(get("/api/v1/assets/" + assetId)
                        .session(sessionB))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("Access denied: You do not own or have permission")));

        // Step 4: User B attempts to download User A's private asset -> 403 Forbidden
        mockMvc.perform(get("/api/v1/assets/" + assetId + "/download")
                        .session(sessionB))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("Access denied: You do not own or have permission")));
    }

    @Test
    @DisplayName("8. Authenticated session persists and GET /api/v1/auth/me returns user profile")
    void testAuthMeReturnsCurrentUserDetails() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")
                        .session(sessionA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.email", is("usera@trustlens.internal")))
                .andExpect(jsonPath("$.data.firstName", is("Alice")))
                .andExpect(jsonPath("$.data.lastName", is("Owner")))
                .andExpect(jsonPath("$.data.roles", hasItem("ROLE_USER")));
    }
}
