package com.trustlens.investigation.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustlens.asset.entity.DigitalAsset;
import com.trustlens.asset.repository.DigitalAssetRepository;
import com.trustlens.audit.service.AuditService;
import com.trustlens.evidence.dto.EvidenceItemResponse;
import com.trustlens.evidence.repository.EvidenceItemRepository;
import com.trustlens.exception.AccessDeniedException;
import com.trustlens.exception.ResourceNotFoundException;
import com.trustlens.investigation.dto.*;
import com.trustlens.investigation.entity.Investigation;
import com.trustlens.investigation.entity.ProcessingStatus;
import com.trustlens.investigation.repository.InvestigationRepository;
import com.trustlens.job.dto.AnalysisResultResponse;
import com.trustlens.job.entity.AnalysisJob;
import com.trustlens.job.entity.JobStatus;
import com.trustlens.job.repository.AnalysisJobRepository;
import com.trustlens.job.service.AnalysisJobService;
import com.trustlens.security.SecurityUtils;
import com.trustlens.storage.StorageService;
import com.trustlens.util.CryptoUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

@Service
public class InvestigationServiceImpl implements InvestigationService {

    private static final Logger log = LoggerFactory.getLogger(InvestigationServiceImpl.class);

    private final InvestigationRepository investigationRepository;
    private final DigitalAssetRepository assetRepository;
    private final AnalysisJobRepository jobRepository;
    private final EvidenceItemRepository evidenceRepository;
    private final AnalysisJobService jobService;
    private final StorageService storageService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public InvestigationServiceImpl(
            InvestigationRepository investigationRepository,
            DigitalAssetRepository assetRepository,
            AnalysisJobRepository jobRepository,
            EvidenceItemRepository evidenceRepository,
            AnalysisJobService jobService,
            StorageService storageService,
            AuditService auditService,
            ObjectMapper objectMapper) {
        this.investigationRepository = investigationRepository;
        this.assetRepository = assetRepository;
        this.jobRepository = jobRepository;
        this.evidenceRepository = evidenceRepository;
        this.jobService = jobService;
        this.storageService = storageService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public InvestigationResponse createInvestigation(CreateInvestigationRequest request) {
        String currentUserId = SecurityUtils.getCurrentUserId();

        // 1. Verify digital asset exists and user has access
        DigitalAsset asset = assetRepository.findById(request.assetId())
                .orElseThrow(() -> new ResourceNotFoundException("DigitalAsset", "id", request.assetId()));

        if (!asset.getOwnerId().equals(currentUserId) && !SecurityUtils.isAdmin()) {
            throw new AccessDeniedException("Access denied: You do not own the asset being investigated.");
        }

        // 2. Verify SHA-256 integrity from storage prior to investigation
        try (InputStream stream = storageService.retrieve(asset.getStorageKey())) {
            String currentDiskHash = CryptoUtils.sha256Hex(stream);
            if (!currentDiskHash.equalsIgnoreCase(asset.getSha256Hash())) {
                log.error("Integrity check failed on asset {}: expected {}, found {}",
                        asset.getId(), asset.getSha256Hash(), currentDiskHash);
                throw new IllegalStateException("Asset storage integrity failure: Content hash mismatch prior to investigation.");
            }
        } catch (IOException e) {
            log.error("Failed to read asset from storage for integrity check: {}", e.getMessage());
            throw new ResourceNotFoundException("DigitalAsset storage content unavailable: " + e.getMessage());
        }

        // 3. Persist investigation entity
        Investigation inv = new Investigation();
        inv.setOwnerId(currentUserId);
        inv.setAssetId(asset.getId());
        inv.setTitle(request.title().trim());
        inv.setContentCategory(request.contentCategory());
        inv.setSourceUrl(request.sourceUrl());
        inv.setUserClaimContext(request.userClaimContext());
        inv.setReferenceAssetId(request.referenceAssetId());

        try {
            if (request.selectedMethods() != null) {
                inv.setSelectedMethodsJson(objectMapper.writeValueAsString(request.selectedMethods()));
            }
        } catch (Exception ignored) {}

        inv.setProcessingStatus(ProcessingStatus.CREATED);
        inv = investigationRepository.save(inv);

        // 4. Audit event and queue analysis jobs
        auditService.logAction(currentUserId, "INVESTIGATION_CREATED", "INVESTIGATION", inv.getId(), "SUCCESS", "{\"assetId\":\"" + asset.getId() + "\"}");
        jobService.createJobsForInvestigation(inv.getId(), request.selectedMethods());
        jobService.runPendingJobs();
        log.info("Created investigation [{}] for asset [{}]", inv.getId(), asset.getId());

        return InvestigationResponse.from(inv);
    }

    @Override
    @Transactional(readOnly = true)
    public InvestigationResponse getInvestigationById(String id) {
        Investigation inv = findAndVerifyAccess(id);
        return InvestigationResponse.from(inv);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InvestigationResponse> listMyInvestigations(Pageable pageable) {
        String currentUserId = SecurityUtils.getCurrentUserId();
        return investigationRepository.findByOwnerIdOrderByCreatedAtDesc(currentUserId, pageable)
                .map(InvestigationResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public InvestigationStatusResponse getInvestigationStatus(String id) {
        Investigation inv = findAndVerifyAccess(id);
        List<AnalysisJob> jobs = jobRepository.findByInvestigationIdOrderByCreatedAtAsc(id);

        int total = jobs.size();
        int completed = (int) jobs.stream().filter(j -> j.getStatus() == JobStatus.COMPLETED).count();
        int failed = (int) jobs.stream().filter(j -> j.getStatus() == JobStatus.FAILED).count();
        int queued = (int) jobs.stream().filter(j -> j.getStatus() == JobStatus.QUEUED || j.getStatus() == JobStatus.RUNNING).count();

        return new InvestigationStatusResponse(
                inv.getId(),
                inv.getProcessingStatus(),
                inv.getAuthenticityAssessment(),
                total,
                completed,
                failed,
                queued
        );
    }

    @Override
    @Transactional
    public void cancelInvestigation(String id) {
        Investigation inv = findAndVerifyAccess(id);
        inv.setProcessingStatus(ProcessingStatus.CANCELLED);
        investigationRepository.save(inv);

        List<AnalysisJob> jobs = jobRepository.findByInvestigationIdOrderByCreatedAtAsc(id);
        for (AnalysisJob job : jobs) {
            if (job.getStatus() == JobStatus.QUEUED || job.getStatus() == JobStatus.RUNNING) {
                job.setStatus(JobStatus.CANCELLED);
                jobRepository.save(job);
            }
        }
    }

    @Override
    @Transactional
    public void retryFailedJobs(String id) {
        findAndVerifyAccess(id);
        List<AnalysisJob> jobs = jobRepository.findByInvestigationIdOrderByCreatedAtAsc(id);
        for (AnalysisJob job : jobs) {
            if (job.getStatus() == JobStatus.FAILED) {
                jobService.retryJob(job.getId());
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<EvidenceItemResponse> getEvidence(String id) {
        findAndVerifyAccess(id);
        return evidenceRepository.findByInvestigationIdOrderByCreatedAtAsc(id).stream()
                .map(EvidenceItemResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AnalysisResultResponse> getResults(String id) {
        findAndVerifyAccess(id);
        return jobService.getResultsForInvestigation(id);
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.Map<String, Object> getUserDashboardStats() {
        String currentUserId = SecurityUtils.getCurrentUserId();
        List<Investigation> list = investigationRepository.findByOwnerIdOrderByCreatedAtDesc(currentUserId, Pageable.unpaged()).getContent();
        long total = list.size();
        long verified = list.stream().filter(i -> i.getAuthenticityAssessment() != null && (i.getAuthenticityAssessment().name().contains("VERIFIED") || i.getAuthenticityAssessment().name().contains("AUTHENTIC"))).count();
        long mismatches = list.stream().filter(i -> i.getAuthenticityAssessment() != null && i.getAuthenticityAssessment().name().contains("MISMATCH")).count();
        long suspicious = list.stream().filter(i -> i.getAuthenticityAssessment() != null && (i.getAuthenticityAssessment().name().contains("MANIPULATED") || i.getAuthenticityAssessment().name().contains("MISLEADING"))).count();
        long pending = list.stream().filter(i -> i.getProcessingStatus() == ProcessingStatus.QUEUED || i.getProcessingStatus() == ProcessingStatus.PROCESSING || i.getProcessingStatus() == ProcessingStatus.CREATED).count();
        long unverified = total - (verified + mismatches + suspicious);
        if (unverified < 0) unverified = 0;

        java.util.Map<String, Object> stats = new java.util.HashMap<>();
        stats.put("total", total);
        stats.put("verified", verified);
        stats.put("mismatches", mismatches);
        stats.put("suspicious", suspicious);
        stats.put("pending", pending);
        stats.put("unverified", unverified);
        return stats;
    }

    private Investigation findAndVerifyAccess(String id) {
        Investigation inv = investigationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Investigation", "id", id));
        String currentUserId = SecurityUtils.getCurrentUserId();

        if (!inv.getOwnerId().equals(currentUserId) && !SecurityUtils.isAdmin()) {
            throw new AccessDeniedException("Access denied: You do not have permission to view investigation " + id);
        }
        return inv;
    }
}
