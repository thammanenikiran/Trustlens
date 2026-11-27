package com.trustlens.admin.controller;

import com.trustlens.admin.dto.AdminDashboardStats;
import com.trustlens.admin.dto.AssignRolesRequest;
import com.trustlens.admin.dto.ReviewIssuerRequest;
import com.trustlens.admin.service.AdminService;
import com.trustlens.audit.entity.AuditLog;
import com.trustlens.common.ApiResponse;
import com.trustlens.common.PageResponse;
import com.trustlens.issuer.dto.IssuerApplicationResponse;
import com.trustlens.issuer.entity.IssuerApplicationStatus;
import com.trustlens.user.dto.UserResponse;
import com.trustlens.user.entity.UserStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Administration", description = "System metrics, user moderation, issuer approval, and audit logs")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping({"/stats", "/overview-stats"})
    @Operation(summary = "Get system dashboard metrics calculated from database")
    public ResponseEntity<ApiResponse<AdminDashboardStats>> getDashboardStats() {
        return ResponseEntity.ok(ApiResponse.success(adminService.getDashboardStatistics()));
    }

    @GetMapping("/users")
    @Operation(summary = "List, filter, and search system users")
    public ResponseEntity<ApiResponse<PageResponse<UserResponse>>> listUsers(
            @RequestParam(required = false) UserStatus status,
            @RequestParam(required = false) String keyword,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(adminService.listUsers(status, keyword, pageable))));
    }

    @PostMapping("/users/{id}/suspend")
    @Operation(summary = "Suspend a user account")
    public ResponseEntity<ApiResponse<UserResponse>> suspendUser(
            @PathVariable String id,
            @RequestParam(defaultValue = "Administrative action") String reason) {
        return ResponseEntity.ok(ApiResponse.success(adminService.suspendUser(id, reason), "User suspended successfully"));
    }

    @PostMapping("/users/{id}/reactivate")
    @Operation(summary = "Reactivate a suspended user account")
    public ResponseEntity<ApiResponse<UserResponse>> reactivateUser(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(adminService.reactivateUser(id), "User reactivated successfully"));
    }

    @PostMapping("/users/{id}/roles")
    @Operation(summary = "Assign roles to a user")
    public ResponseEntity<ApiResponse<UserResponse>> assignRoles(
            @PathVariable String id,
            @Valid @RequestBody AssignRolesRequest request) {
        return ResponseEntity.ok(ApiResponse.success(adminService.assignRoles(id, request), "Roles assigned successfully"));
    }

    @GetMapping("/issuers")
    @Operation(summary = "List issuer applications by status")
    public ResponseEntity<ApiResponse<PageResponse<IssuerApplicationResponse>>> listIssuerApplications(
            @RequestParam(required = false, defaultValue = "PENDING") IssuerApplicationStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(adminService.listIssuerApplications(status, pageable))));
    }

    @PostMapping("/issuers/{id}/approve")
    @Operation(summary = "Approve an issuer onboarding application")
    public ResponseEntity<ApiResponse<Void>> approveIssuer(
            @PathVariable String id,
            @Valid @RequestBody ReviewIssuerRequest request) {
        adminService.approveIssuerApplication(id, request);
        return ResponseEntity.ok(ApiResponse.success(null, "Issuer application approved successfully"));
    }

    @PostMapping("/issuers/{id}/reject")
    @Operation(summary = "Reject an issuer onboarding application")
    public ResponseEntity<ApiResponse<Void>> rejectIssuer(
            @PathVariable String id,
            @Valid @RequestBody ReviewIssuerRequest request) {
        adminService.rejectIssuerApplication(id, request);
        return ResponseEntity.ok(ApiResponse.success(null, "Issuer application rejected"));
    }

    @GetMapping("/audit-logs")
    @Operation(summary = "Query and retrieve audit trail logs")
    public ResponseEntity<ApiResponse<PageResponse<AuditLog>>> getAuditLogs(
            @RequestParam(required = false) String actorId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String resourceType,
            @PageableDefault(size = 30) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(adminService.getAuditLogs(actorId, action, resourceType, pageable))));
    }

    @GetMapping("/system-health")
    @Operation(summary = "Inspect JVM health and system operational status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getSystemHealth() {
        return ResponseEntity.ok(ApiResponse.success(adminService.getSystemHealth()));
    }

    @GetMapping("/integrations")
    @Operation(summary = "View operational state of external services")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getIntegrationsStatus() {
        return ResponseEntity.ok(ApiResponse.success(adminService.getIntegrationsStatus()));
    }
}
