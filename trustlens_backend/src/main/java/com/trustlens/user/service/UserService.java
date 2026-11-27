package com.trustlens.user.service;

import com.trustlens.user.dto.ChangePasswordRequest;
import com.trustlens.user.dto.UpdateProfileRequest;
import com.trustlens.user.dto.UserResponse;
import com.trustlens.user.entity.UserSecurityEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface UserService {
    UserResponse getProfile();
    UserResponse updateProfile(UpdateProfileRequest request);
    void changePassword(ChangePasswordRequest request);
    Page<UserSecurityEvent> getSecurityActivity(Pageable pageable);
    void requestAccountDeletion();
}
