package com.trustlens.user.controller;

import com.trustlens.common.ApiResponse;
import com.trustlens.common.PageResponse;
import com.trustlens.user.dto.ChangePasswordRequest;
import com.trustlens.user.dto.UpdateProfileRequest;
import com.trustlens.user.dto.UserResponse;
import com.trustlens.user.entity.UserSecurityEvent;
import com.trustlens.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "User Management", description = "Current authenticated user profile and preference operations")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    @Operation(summary = "View current user profile")
    public ResponseEntity<ApiResponse<UserResponse>> getProfile() {
        return ResponseEntity.ok(ApiResponse.success(userService.getProfile()));
    }

    @PatchMapping("/me")
    @Operation(summary = "Update current user profile details")
    public ResponseEntity<ApiResponse<UserResponse>> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.success(userService.updateProfile(request), "Profile updated successfully"));
    }

    @PostMapping("/me/change-password")
    @Operation(summary = "Change password for authenticated user")
    public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(request);
        return ResponseEntity.ok(ApiResponse.success(null, "Password changed successfully"));
    }

    @GetMapping("/me/activity")
    @Operation(summary = "Retrieve user security activity and event history")
    public ResponseEntity<ApiResponse<PageResponse<UserSecurityEvent>>> getSecurityActivity(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(userService.getSecurityActivity(pageable))));
    }

    @DeleteMapping("/me")
    @Operation(summary = "Request account deletion workflow")
    public ResponseEntity<ApiResponse<Void>> deleteAccount() {
        userService.requestAccountDeletion();
        return ResponseEntity.ok(ApiResponse.success(null, "Account marked for deletion"));
    }
}
