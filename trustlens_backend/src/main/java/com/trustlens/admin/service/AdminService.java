package com.trustlens.admin.service;

import com.trustlens.admin.dto.AdminDashboardStats;
import com.trustlens.admin.dto.AssignRolesRequest;
import com.trustlens.admin.dto.ReviewIssuerRequest;
import com.trustlens.audit.entity.AuditLog;
import com.trustlens.issuer.dto.IssuerApplicationResponse;
import com.trustlens.issuer.entity.IssuerApplicationStatus;
import com.trustlens.user.dto.UserResponse;
import com.trustlens.user.entity.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Map;

public interface AdminService {
    AdminDashboardStats getDashboardStatistics();
    Page<UserResponse> listUsers(UserStatus status, String keyword, Pageable pageable);
    UserResponse suspendUser(String userId, String reason);
    UserResponse reactivateUser(String userId);
    UserResponse assignRoles(String userId, AssignRolesRequest request);
    Page<IssuerApplicationResponse> listIssuerApplications(IssuerApplicationStatus status, Pageable pageable);
    void approveIssuerApplication(String applicationId, ReviewIssuerRequest request);
    void rejectIssuerApplication(String applicationId, ReviewIssuerRequest request);
    Page<AuditLog> getAuditLogs(String actorId, String action, String resourceType, Pageable pageable);
    Map<String, Object> getSystemHealth();
    Map<String, Object> getIntegrationsStatus();
}
