package com.trustlens.auth;

import com.trustlens.auth.dto.RegisterRequest;
import com.trustlens.auth.service.AuthServiceImpl;
import com.trustlens.exception.DuplicateResourceException;
import com.trustlens.notification.service.MailService;
import com.trustlens.security.LoginAttemptService;
import com.trustlens.user.dto.UserResponse;
import com.trustlens.user.entity.Role;
import com.trustlens.user.entity.User;
import com.trustlens.user.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private EmailVerificationTokenRepository emailTokenRepository;

    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Mock
    private UserSecurityEventRepository securityEventRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private MailService mailService;

    private LoginAttemptService loginAttemptService;
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        loginAttemptService = new LoginAttemptService();
        authService = new AuthServiceImpl(
                userRepository,
                roleRepository,
                emailTokenRepository,
                passwordResetTokenRepository,
                securityEventRepository,
                passwordEncoder,
                authenticationManager,
                loginAttemptService,
                mailService
        );
    }

    @Test
    @DisplayName("Should successfully register a new user and encode password")
    void shouldRegisterNewUser() {
        RegisterRequest request = new RegisterRequest("newuser@trustlens.internal", "SecurePassword123!", "Jane", "Doe");
        MockHttpServletRequest httpRequest = new MockHttpServletRequest();

        when(userRepository.existsByEmailIgnoreCase("newuser@trustlens.internal")).thenReturn(false);
        when(roleRepository.findByName("ROLE_USER")).thenReturn(Optional.of(new Role("ROLE_USER", "Standard user")));
        when(passwordEncoder.encode("SecurePassword123!")).thenReturn("$2a$12$hashedPasswordExample");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId("generated-user-uuid");
            return u;
        });

        UserResponse response = authService.register(request, httpRequest);

        assertNotNull(response);
        assertEquals("newuser@trustlens.internal", response.email());
        assertEquals("Jane", response.firstName());
        verify(passwordEncoder).encode("SecurePassword123!");
    }

    @Test
    @DisplayName("Should reject registration with duplicate email")
    void shouldRejectDuplicateEmail() {
        RegisterRequest request = new RegisterRequest("existing@trustlens.internal", "SecurePassword123!", "Jane", "Doe");
        MockHttpServletRequest httpRequest = new MockHttpServletRequest();

        when(userRepository.existsByEmailIgnoreCase("existing@trustlens.internal")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> authService.register(request, httpRequest));
    }
}
