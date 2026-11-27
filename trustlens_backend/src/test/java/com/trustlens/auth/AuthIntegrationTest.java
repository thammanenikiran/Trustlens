package com.trustlens.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustlens.auth.dto.LoginRequest;
import com.trustlens.auth.dto.RegisterRequest;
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
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Optional;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private EmailVerificationTokenRepository emailTokenRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private com.trustlens.asset.repository.DigitalAssetRepository assetRepository;

    @Autowired
    private com.trustlens.asset.repository.AssetVersionRepository versionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        versionRepository.deleteAll();
        assetRepository.deleteAll();
        emailTokenRepository.deleteAll();
        passwordResetTokenRepository.deleteAll();
        userRepository.deleteAll();

        if (roleRepository.findByName("ROLE_USER").isEmpty()) {
            roleRepository.save(new Role("ROLE_USER", "Standard application user"));
        }
        if (roleRepository.findByName("ROLE_ADMIN").isEmpty()) {
            roleRepository.save(new Role("ROLE_ADMIN", "System administrator"));
        }
    }

    @Test
    @DisplayName("1. User registration succeeds with 201 Created and persists correctly")
    void testUserRegistrationSuccess() throws Exception {
        System.out.println("--> Executing test 1: testUserRegistrationSuccess");
        RegisterRequest registerReq = new RegisterRequest(
                "investigator@trustlens.internal",
                "SecureAuthPass123!",
                "John",
                "Investigator"
        );

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", containsString("Account registered successfully")))
                .andExpect(jsonPath("$.data.email", is("investigator@trustlens.internal")))
                .andExpect(jsonPath("$.data.firstName", is("John")))
                .andExpect(jsonPath("$.data.lastName", is("Investigator")))
                .andExpect(jsonPath("$.data.status", is("ACTIVE")))
                .andExpect(jsonPath("$.data.roles", hasItem("ROLE_USER")));

        // Verify persistence in MySQL / DB
        Optional<User> persistedUser = userRepository.findByEmailIgnoreCase("investigator@trustlens.internal");
        assertTrue(persistedUser.isPresent(), "User must be persisted in database");
        User user = persistedUser.get();
        assertEquals("investigator@trustlens.internal", user.getEmail());
        assertEquals(UserStatus.ACTIVE, user.getStatus());
        assertTrue(user.hasRole("ROLE_USER"), "User must have ROLE_USER");
        assertTrue(passwordEncoder.matches("SecureAuthPass123!", user.getPasswordHash()),
                "BCrypt password hash must match the original raw password");
    }

    @Test
    @DisplayName("2. Duplicate registration returns 409 Conflict")
    void testDuplicateRegistrationFails() throws Exception {
        System.out.println("--> Executing test 2: testDuplicateRegistrationFails");
        RegisterRequest registerReq = new RegisterRequest(
                "duplicate@trustlens.internal",
                "SecureAuthPass123!",
                "Alice",
                "Smith"
        );

        // First registration
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated());

        // Duplicate registration
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("already exists")));
    }

    @Test
    @DisplayName("3. Login with invalid password returns 401 Unauthorized")
    void testLoginWithInvalidPassword() throws Exception {
        System.out.println("--> Executing test 3: testLoginWithInvalidPassword");
        RegisterRequest registerReq = new RegisterRequest(
                "wrongpass@trustlens.internal",
                "CorrectPassword123!",
                "Bob",
                "Jones"
        );

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated());

        LoginRequest wrongLoginReq = new LoginRequest("wrongpass@trustlens.internal", "WrongPassword999!");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(wrongLoginReq)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Invalid email or password")));
    }

    @Test
    @DisplayName("4. Login for non-existent user returns 401 Unauthorized")
    void testLoginWithNonExistentUser() throws Exception {
        System.out.println("--> Executing test 4: testLoginWithNonExistentUser");
        LoginRequest nonExistentLoginReq = new LoginRequest("unknown@trustlens.internal", "SomePassword123!");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(nonExistentLoginReq)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Invalid email or password")));
    }

    @Test
    @DisplayName("5. Newly registered user can successfully log in and access protected endpoints")
    void testRegisterLoginAndAccessProtectedEndpoint() throws Exception {
        System.out.println("--> Executing test 5: testRegisterLoginAndAccessProtectedEndpoint");
        // Step A: Register new user
        RegisterRequest registerReq = new RegisterRequest(
                "verified.analyst@trustlens.internal",
                "ValidSecretPassword456!",
                "Sarah",
                "Connor"
        );

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status", is("ACTIVE")));

        // Step B: Attempt login with registered credentials
        LoginRequest loginReq = new LoginRequest("verified.analyst@trustlens.internal", "ValidSecretPassword456!");

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Authentication successful")))
                .andExpect(jsonPath("$.data.email", is("verified.analyst@trustlens.internal")))
                .andExpect(jsonPath("$.data.firstName", is("Sarah")))
                .andExpect(jsonPath("$.data.status", is("ACTIVE")))
                .andReturn();

        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertNotNull(session, "A secure session must be established upon successful login");

        // Step C: Access protected endpoint /api/v1/users/me without session -> Expect 401 Unauthorized
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("Authentication required")));

        // Step D: Access protected endpoint /api/v1/users/me WITH valid session -> Expect 200 OK
        mockMvc.perform(get("/api/v1/users/me")
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.email", is("verified.analyst@trustlens.internal")))
                .andExpect(jsonPath("$.data.firstName", is("Sarah")));

        // Step E: Access /api/v1/auth/me WITH valid session -> Expect 200 OK
        mockMvc.perform(get("/api/v1/auth/me")
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.email", is("verified.analyst@trustlens.internal")));
    }
}
