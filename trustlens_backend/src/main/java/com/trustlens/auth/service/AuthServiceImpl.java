package com.trustlens.auth.service;

import com.trustlens.auth.dto.*;
import com.trustlens.exception.*;
import com.trustlens.notification.service.MailService;
import com.trustlens.security.CustomUserDetails;
import com.trustlens.security.LoginAttemptService;
import com.trustlens.security.SecurityUtils;
import com.trustlens.user.dto.UserResponse;
import com.trustlens.user.entity.*;
import com.trustlens.user.repository.*;
import com.trustlens.util.CryptoUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collections;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final EmailVerificationTokenRepository emailTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final UserSecurityEventRepository securityEventRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final LoginAttemptService loginAttemptService;
    private final MailService mailService;

    @Value("${trustlens.security.token.email-verification-validity-hours:24}")
    private int emailTokenHours;

    @Value("${trustlens.security.token.password-reset-validity-minutes:30}")
    private int passwordResetMinutes;

    public AuthServiceImpl(
            UserRepository userRepository,
            RoleRepository roleRepository,
            EmailVerificationTokenRepository emailTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            UserSecurityEventRepository securityEventRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            LoginAttemptService loginAttemptService,
            MailService mailService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.emailTokenRepository = emailTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.securityEventRepository = securityEventRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.loginAttemptService = loginAttemptService;
        this.mailService = mailService;
    }

    @Override
    @Transactional
    public UserResponse register(RegisterRequest request, HttpServletRequest httpRequest) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("An account with this email address already exists");
        }

        Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> new ResourceNotFoundException("Role", "name", "ROLE_USER"));

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setRoles(Collections.singleton(userRole));
        
        // If mail is configured, set to PENDING_VERIFICATION; if mail is disabled in dev mode, activate directly
        if (mailService.isMailConfigured()) {
            user.setStatus(UserStatus.PENDING_VERIFICATION);
        } else {
            user.setStatus(UserStatus.ACTIVE);
        }

        user = userRepository.save(user);

        logSecurityEvent(user.getId(), "USER_REGISTERED", httpRequest, "User account registered");

        if (mailService.isMailConfigured()) {
            String plainToken = CryptoUtils.generateRandomToken(32);
            String tokenHash = CryptoUtils.sha256Hex(plainToken);

            EmailVerificationToken tokenEntity = new EmailVerificationToken();
            tokenEntity.setUser(user);
            tokenEntity.setTokenHash(tokenHash);
            tokenEntity.setExpiresAt(Instant.now().plus(emailTokenHours, ChronoUnit.HOURS));
            emailTokenRepository.save(tokenEntity);

            try {
                mailService.sendVerificationEmail(user.getEmail(), plainToken);
            } catch (Exception ex) {
                log.error("Failed to deliver verification email to {}: {}", user.getEmail(), ex.getMessage());
            }
        }

        return UserResponse.from(user);
    }

    @Override
    @Transactional
    public UserResponse login(LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        String email = request.email().trim().toLowerCase();

        if (loginAttemptService.isBlocked(email)) {
            Instant lockedUntil = loginAttemptService.getLockoutUntil(email);
            logSecurityEvent(null, "LOGIN_RATE_LIMITED", httpRequest, "Login attempted on rate-limited account: " + email);
            throw new LockedException("Too many failed login attempts. Account temporarily locked until " + lockedUntil);
        }

        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.password())
            );

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);

            HttpSession session = httpRequest.getSession(true);
            session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
            new HttpSessionSecurityContextRepository().saveContext(context, httpRequest, httpResponse);

            loginAttemptService.loginSucceeded(email);

            CustomUserDetails userDetails = (CustomUserDetails) auth.getPrincipal();
            User user = userDetails.getUser();
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
            userRepository.save(user);

            logSecurityEvent(user.getId(), "LOGIN_SUCCESS", httpRequest, "Successful user login");

            return UserResponse.from(user);
        } catch (BadCredentialsException ex) {
            loginAttemptService.loginFailed(email);
            userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
                user.setFailedLoginAttempts(user.getFailedLoginAttempts() + 1);
                if (user.getFailedLoginAttempts() >= 5) {
                    user.setLockedUntil(Instant.now().plus(15, ChronoUnit.MINUTES));
                }
                userRepository.save(user);
            });
            logSecurityEvent(null, "LOGIN_FAILED", httpRequest, "Failed login attempt for " + email);
            throw ex;
        }
    }

    @Override
    public void logout(HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        SecurityUtils.getCurrentUserDetails().ifPresent(u ->
                logSecurityEvent(u.getId(), "LOGOUT", httpRequest, "User logged out")
        );
        SecurityContextHolder.clearContext();
        HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser() {
        User user = SecurityUtils.getCurrentUser();
        return UserResponse.from(user);
    }

    @Override
    @Transactional
    public void verifyEmail(VerifyEmailRequest request, HttpServletRequest httpRequest) {
        String tokenHash = CryptoUtils.sha256Hex(request.token().trim());
        EmailVerificationToken token = emailTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ValidationException("Invalid or expired email verification token"));

        if (token.isUsed()) {
            throw new ValidationException("Verification token has already been used");
        }
        if (token.isExpired()) {
            throw new ValidationException("Verification token has expired. Please request a new one.");
        }

        token.setUsedAt(Instant.now());
        emailTokenRepository.save(token);

        User user = token.getUser();
        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);

        logSecurityEvent(user.getId(), "EMAIL_VERIFIED", httpRequest, "User email successfully verified");
    }

    @Override
    @Transactional
    public void resendVerification(ResendVerificationRequest request, HttpServletRequest httpRequest) {
        if (!mailService.isMailConfigured()) {
            throw new ServiceUnavailableException("Email verification service is currently unconfigured or unavailable. Please contact the administrator.");
        }
        String email = request.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));

        if (user.getStatus() == UserStatus.ACTIVE) {
            throw new ValidationException("Account is already verified and active");
        }

        emailTokenRepository.deleteByUser(user);

        String plainToken = CryptoUtils.generateRandomToken(32);
        String tokenHash = CryptoUtils.sha256Hex(plainToken);

        EmailVerificationToken token = new EmailVerificationToken();
        token.setUser(user);
        token.setTokenHash(tokenHash);
        token.setExpiresAt(Instant.now().plus(emailTokenHours, ChronoUnit.HOURS));
        emailTokenRepository.save(token);

        mailService.sendVerificationEmail(user.getEmail(), plainToken);
        logSecurityEvent(user.getId(), "VERIFICATION_RESENT", httpRequest, "Verification email resent");
    }

    @Override
    @Transactional
    public void forgotPassword(ForgotPasswordRequest request, HttpServletRequest httpRequest) {
        String email = request.email().trim().toLowerCase();
        userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
            passwordResetTokenRepository.deleteByUser(user);

            String plainToken = CryptoUtils.generateRandomToken(32);
            String tokenHash = CryptoUtils.sha256Hex(plainToken);

            PasswordResetToken token = new PasswordResetToken();
            token.setUser(user);
            token.setTokenHash(tokenHash);
            token.setExpiresAt(Instant.now().plus(passwordResetMinutes, ChronoUnit.MINUTES));
            passwordResetTokenRepository.save(token);

            if (mailService.isMailConfigured()) {
                mailService.sendPasswordResetEmail(user.getEmail(), plainToken);
                logSecurityEvent(user.getId(), "PASSWORD_RESET_REQUESTED", httpRequest, "Password reset requested");
            } else {
                log.warn("Password reset token generated for {}, but mail service is disabled. Token: {}", email, plainToken);
                logSecurityEvent(user.getId(), "PASSWORD_RESET_REQUESTED_DEV", httpRequest, "Password reset generated (mail disabled)");
            }
        });
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request, HttpServletRequest httpRequest) {
        String tokenHash = CryptoUtils.sha256Hex(request.token().trim());
        PasswordResetToken token = passwordResetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ValidationException("Invalid or expired password reset token"));

        if (token.isUsed()) {
            throw new ValidationException("Password reset token has already been used");
        }
        if (token.isExpired()) {
            throw new ValidationException("Password reset token has expired. Please request a new one.");
        }

        token.setUsedAt(Instant.now());
        passwordResetTokenRepository.save(token);

        User user = token.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        logSecurityEvent(user.getId(), "PASSWORD_RESET_SUCCESS", httpRequest, "Password successfully reset");
    }

    private void logSecurityEvent(String userId, String eventType, HttpServletRequest request, String details) {
        try {
            UserSecurityEvent event = new UserSecurityEvent();
            event.setUserId(userId);
            event.setEventType(eventType);
            if (request != null) {
                event.setIpAddress(request.getRemoteAddr());
                event.setUserAgent(request.getHeader("User-Agent"));
            }
            event.setDetails(details);
            securityEventRepository.save(event);
        } catch (Exception e) {
            log.error("Failed to persist security event {}: {}", eventType, e.getMessage());
        }
    }
}
