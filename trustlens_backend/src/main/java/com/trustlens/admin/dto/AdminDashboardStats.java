package com.trustlens.admin.dto;

import java.util.Map;

public record AdminDashboardStats(
        long totalUsers,
        long activeUsers,
        long suspendedUsers,
        long pendingVerificationUsers,
        long totalInvestigations,
        long completedInvestigations,
        long processingInvestigations,
        long totalTrustedDocuments,
        long totalAssets,
        long totalStorageBytes,
        long pendingIssuerApplications,
        Map<String, Boolean> integrationsStatus
) {}
