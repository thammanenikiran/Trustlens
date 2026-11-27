package com.trustlens.admin.service;

import com.trustlens.admin.dto.AdminDashboardStats;
import com.trustlens.admin.dto.AssignRolesRequest;
import com.trustlens.admin.dto.ReviewIssuerRequest;
import com.trustlens.asset.entity.AssetStatus;
import com.trustlens.asset.repository.DigitalAssetRepository;
import com.trustlens.audit.entity.AuditLog;
import com.trustlens.audit.service.AuditService;
import com.trustlens.exception.ResourceNotFoundException;
import com.trustlens.exception.ValidationException;
import com.trustlens.investigation.entity.ProcessingStatus;
import com.trustlens.investigation.repository.InvestigationRepository;
import com.trustlens.issuer.dto.IssuerApplicationResponse;
import com.trustlens.issuer.entity.IssuerApplication;
import com.trustlens.issuer.entity.IssuerApplicationStatus;
import com.trustlens.issuer.entity.TrustedDocumentStatus;
import com.trustlens.issuer.repository.IssuerApplicationRepository;
import com.trustlens.issuer.repository.TrustedDocumentRepository;
import com.trustlens.notification.service.MailService;
import com.trustlens.notification.service.NotificationService;
import com.trustlens.organization.entity.Organization;
import com.trustlens.organization.entity.OrganizationMember;
import com.trustlens.organization.entity.OrganizationStatus;
import com.trustlens.organization.repository.OrganizationMemberRepository;
import com.trustlens.organization.repository.OrganizationRepository;
import com.trustlens.security.SecurityUtils;
import com.trustlens.user.dto.UserResponse;
import com.trustlens.user.entity.Role;
import com.trustlens.user.entity.User;
import com.trustlens.user.entity.UserStatus;
import com.trustlens.user.repository.RoleRepository;
import com.trustlens.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class AdminServiceImpl implements AdminService {

    private static final Logger log = LoggerFactory.getLogger(AdminServiceImpl.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final IssuerApplicationRepository applicationRepository;
    private final TrustedDocumentRepository documentRepository;
    private final DigitalAssetRepository assetRepository;
    private final InvestigationRepository investigationRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final MailService mailService;

    @Value("${trustlens.integrations.ai-engine.enabled:false}")
    private boolean aiEngineEnabled;

    @Value("${trustlens.integrations.research-engine.enabled:false}")
    private boolean researchEngineEnabled;

    @Value("${trustlens.integrations.digilocker.enabled:false}")
    private boolean digilockerEnabled;

    public AdminServiceImpl(
            UserRepository userRepository,
            RoleRepository roleRepository,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            IssuerApplicationRepository applicationRepository,
            TrustedDocumentRepository documentRepository,
            DigitalAssetRepository assetRepository,
            InvestigationRepository investigationRepository,
            AuditService auditService,
            NotificationService notificationService,
            MailService mailService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.applicationRepository = applicationRepository;
        this.documentRepository = documentRepository;
        this.assetRepository = assetRepository;
        this.investigationRepository = investigationRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
        this.mailService = mailService;
    }

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardStats getDashboardStatistics() {
        long totalUsers = userRepository.count();
        long activeUsers = userRepository.countByStatus(UserStatus.ACTIVE);
        long suspendedUsers = userRepository.countByStatus(UserStatus.SUSPENDED);
        long pendingUsers = userRepository.countByStatus(UserStatus.PENDING_VERIFICATION);

        long totalInvestigations = investigationRepository.count();
        long completedInvestigations = investigationRepository.countByProcessingStatus(ProcessingStatus.COMPLETED);
        long processingInvestigations = investigationRepository.countByProcessingStatus(ProcessingStatus.PROCESSING);

        long totalTrustedDocs = documentRepository.countByStatus(TrustedDocumentStatus.ACTIVE);
        long totalAssets = assetRepository.countByStatus(AssetStatus.ACTIVE);
        Long totalStorageBytes = assetRepository.getTotalStorageBytes();

        long pendingApplications = applicationRepository.countByStatus(IssuerApplicationStatus.PENDING);

        Map<String, Boolean> integrations = Map.of(
                "aiEngine", aiEngineEnabled,
                "researchEngine", researchEngineEnabled,
                "digilocker", digilockerEnabled,
                "mailProvider", mailService.isMailConfigured()
        );

        return new AdminDashboardStats(
                totalUsers,
                activeUsers,
                suspendedUsers,
                pendingUsers,
                totalInvestigations,
                completedInvestigations,
                processingInvestigations,
                totalTrustedDocs,
                totalAssets,
                totalStorageBytes != null ? totalStorageBytes : 0L,
                pendingApplications,
                integrations
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserResponse> listUsers(UserStatus status, String keyword, Pageable pageable) {
        return userRepository.searchUsers(status, keyword, pageable)
                .map(UserResponse::from);
    }

    @Override
    @Transactional
    public UserResponse suspendUser(String userId, String reason) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        user.setStatus(UserStatus.SUSPENDED);
        user = userRepository.save(user);

        String adminId = SecurityUtils.getCurrentUserId();
        auditService.logAction(adminId, "USER_SUSPEND", "USER", userId, "SUCCESS", "{\"reason\":\"" + reason + "\"}");
        notificationService.sendNotification(userId, "Account Suspended", "Your TrustLens account has been suspended by an administrator. Reason: " + reason, "SECURITY_ALERT", "USER", userId);

        return UserResponse.from(user);
    }

    @Override
    @Transactional
    public UserResponse reactivateUser(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        user.setStatus(UserStatus.ACTIVE);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user = userRepository.save(user);

        String adminId = SecurityUtils.getCurrentUserId();
        auditService.logAction(adminId, "USER_REACTIVATE", "USER", userId, "SUCCESS", null);
        notificationService.sendNotification(userId, "Account Reactivated", "Your TrustLens account has been reactivated.", "ACCOUNT_STATUS", "USER", userId);

        return UserResponse.from(user);
    }

    @Override
    @Transactional
    public UserResponse assignRoles(String userId, AssignRolesRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        Set<Role> roles = new HashSet<>();
        for (String roleName : request.roleNames()) {
            String formatted = roleName.startsWith("ROLE_") ? roleName : "ROLE_" + roleName;
            Role role = roleRepository.findByName(formatted)
                    .orElseThrow(() -> new ValidationException("Role not found: " + formatted));
            roles.add(role);
        }

        user.setRoles(roles);
        user = userRepository.save(user);

        String adminId = SecurityUtils.getCurrentUserId();
        auditService.logAction(adminId, "ASSIGN_ROLES", "USER", userId, "SUCCESS", "{\"roles\":\"" + request.roleNames() + "\"}");

        return UserResponse.from(user);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<IssuerApplicationResponse> listIssuerApplications(IssuerApplicationStatus status, Pageable pageable) {
        return applicationRepository.findByStatus(status != null ? status : IssuerApplicationStatus.PENDING, pageable)
                .map(IssuerApplicationResponse::from);
    }

    @Override
    @Transactional
    public void approveIssuerApplication(String applicationId, ReviewIssuerRequest request) {
        IssuerApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("IssuerApplication", "id", applicationId));

        User admin = SecurityUtils.getCurrentUser();
        app.setStatus(IssuerApplicationStatus.APPROVED);
        app.setReviewer(admin);
        app.setDecisionReason(request.decisionReason());
        app.setReviewedAt(Instant.now());
        applicationRepository.save(app);

        // Activate Organization
        Organization org = app.getOrganization();
        org.setStatus(OrganizationStatus.ACTIVE);
        organizationRepository.save(org);

        // Add applicant as ORG_ADMIN member
        User applicant = app.getApplicant();
        if (!memberRepository.existsByOrganizationIdAndUserId(org.getId(), applicant.getId())) {
            OrganizationMember member = new OrganizationMember();
            member.setOrganization(org);
            member.setUser(applicant);
            member.setRole("ORG_ADMIN");
            member.setStatus("ACTIVE");
            memberRepository.save(member);
        }

        // Grant ROLE_ISSUER to applicant
        Role issuerRole = roleRepository.findByName("ROLE_ISSUER").orElseGet(() ->
                roleRepository.save(new Role("ROLE_ISSUER", "Authorized organization issuer")));
        applicant.getRoles().add(issuerRole);
        userRepository.save(applicant);

        auditService.logAction(admin.getId(), "APPROVE_ISSUER", "ISSUER_APPLICATION", applicationId, "SUCCESS", "{\"orgId\":\"" + org.getId() + "\"}");
        notificationService.sendNotification(applicant.getId(), "Issuer Application Approved",
                "Congratulations! Your issuer application for " + org.getName() + " has been approved.", "ISSUER_APPROVED", "ORGANIZATION", org.getId());
    }

    @Override
    @Transactional
    public void rejectIssuerApplication(String applicationId, ReviewIssuerRequest request) {
        IssuerApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("IssuerApplication", "id", applicationId));

        User admin = SecurityUtils.getCurrentUser();
        app.setStatus(IssuerApplicationStatus.REJECTED);
        app.setReviewer(admin);
        app.setDecisionReason(request.decisionReason());
        app.setReviewedAt(Instant.now());
        applicationRepository.save(app);

        auditService.logAction(admin.getId(), "REJECT_ISSUER", "ISSUER_APPLICATION", applicationId, "SUCCESS", "{\"reason\":\"" + request.decisionReason() + "\"}");
        notificationService.sendNotification(app.getApplicant().getId(), "Issuer Application Rejected",
                "Your issuer application for " + app.getOrganization().getName() + " was not approved. Reason: " + request.decisionReason(), "ISSUER_REJECTED", "ORGANIZATION", app.getOrganization().getId());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditLog> getAuditLogs(String actorId, String action, String resourceType, Pageable pageable) {
        return auditService.getAuditLogs(actorId, action, resourceType, pageable);
    }

    @Override
    public Map<String, Object> getSystemHealth() {
        Runtime runtime = Runtime.getRuntime();
        return Map.of(
                "status", "UP",
                "jvmFreeMemoryMb", runtime.freeMemory() / (1024 * 1024),
                "jvmTotalMemoryMb", runtime.totalMemory() / (1024 * 1024),
                "jvmMaxMemoryMb", runtime.maxMemory() / (1024 * 1024),
                "availableProcessors", runtime.availableProcessors(),
                "timestamp", Instant.now()
        );
    }

    @Override
    public Map<String, Object> getIntegrationsStatus() {
        return Map.of(
                "aiEngineEnabled", aiEngineEnabled,
                "researchEngineEnabled", researchEngineEnabled,
                "digilockerEnabled", digilockerEnabled,
                "mailProviderConfigured", mailService.isMailConfigured()
        );
    }
}
