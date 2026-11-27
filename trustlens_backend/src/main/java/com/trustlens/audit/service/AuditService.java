package com.trustlens.audit.service;

import com.trustlens.audit.entity.AuditLog;
import com.trustlens.audit.repository.AuditLogRepository;
import com.trustlens.common.CorrelationContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void logAction(String actorId, String action, String resourceType, String resourceId, String outcome, String contextJson) {
        try {
            AuditLog audit = new AuditLog();
            audit.setActorId(actorId);
            audit.setAction(action);
            audit.setResourceType(resourceType);
            audit.setResourceId(resourceId);
            audit.setOutcome(outcome);
            audit.setCorrelationId(CorrelationContext.getCorrelationId());
            audit.setSecurityContextJson(contextJson);
            audit.setTimestamp(Instant.now());

            auditLogRepository.save(audit);
        } catch (Exception e) {
            log.error("Failed to write audit log for action {}: {}", action, e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> getAuditLogs(String actorId, String action, String resourceType, Pageable pageable) {
        return auditLogRepository.searchLogs(actorId, action, resourceType, pageable);
    }
}
