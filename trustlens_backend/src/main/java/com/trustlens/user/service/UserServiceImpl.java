package com.trustlens.user.service;

import com.trustlens.exception.ValidationException;
import com.trustlens.security.SecurityUtils;
import com.trustlens.user.dto.ChangePasswordRequest;
import com.trustlens.user.dto.UpdateProfileRequest;
import com.trustlens.user.dto.UserResponse;
import com.trustlens.user.entity.User;
import com.trustlens.user.entity.UserSecurityEvent;
import com.trustlens.user.entity.UserStatus;
import com.trustlens.user.repository.UserRepository;
import com.trustlens.user.repository.UserSecurityEventRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserSecurityEventRepository securityEventRepository;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(
            UserRepository userRepository,
            UserSecurityEventRepository securityEventRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.securityEventRepository = securityEventRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getProfile() {
        return UserResponse.from(SecurityUtils.getCurrentUser());
    }

    @Override
    @Transactional
    public UserResponse updateProfile(UpdateProfileRequest request) {
        User user = SecurityUtils.getCurrentUser();
        if (request.firstName() != null && !request.firstName().isBlank()) {
            user.setFirstName(request.firstName().trim());
        }
        if (request.lastName() != null && !request.lastName().isBlank()) {
            user.setLastName(request.lastName().trim());
        }
        user = userRepository.save(user);

        logSecurityEvent(user.getId(), "PROFILE_UPDATED", "User updated personal profile");
        return UserResponse.from(user);
    }

    @Override
    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        User user = SecurityUtils.getCurrentUser();
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ValidationException("Current password provided does not match");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        logSecurityEvent(user.getId(), "PASSWORD_CHANGED", "User successfully changed password");
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserSecurityEvent> getSecurityActivity(Pageable pageable) {
        String userId = SecurityUtils.getCurrentUserId();
        return securityEventRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
    }

    @Override
    @Transactional
    public void requestAccountDeletion() {
        User user = SecurityUtils.getCurrentUser();
        user.setStatus(UserStatus.DELETED);
        userRepository.save(user);

        logSecurityEvent(user.getId(), "ACCOUNT_DELETED", "User initiated account deletion workflow");
    }

    private void logSecurityEvent(String userId, String eventType, String details) {
        UserSecurityEvent event = new UserSecurityEvent();
        event.setUserId(userId);
        event.setEventType(eventType);
        event.setDetails(details);
        securityEventRepository.save(event);
    }
}
