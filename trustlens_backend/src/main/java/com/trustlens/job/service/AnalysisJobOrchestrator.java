package com.trustlens.job.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustlens.asset.entity.DigitalAsset;
import com.trustlens.asset.entity.FileType;
import com.trustlens.asset.repository.DigitalAssetRepository;
import com.trustlens.audit.service.AuditService;
import com.trustlens.evidence.entity.EvidenceCategory;
import com.trustlens.evidence.entity.EvidenceItem;
import com.trustlens.evidence.entity.ReferenceTrustLevel;
import com.trustlens.evidence.repository.EvidenceItemRepository;
import com.trustlens.evidence.service.EvidenceAssessmentService;
import com.trustlens.integration.ai.AiAnalysisClient;
import com.trustlens.integration.ai.dto.AiForensicReport;
import com.trustlens.integration.research.ResearchServiceClient;
import com.trustlens.integration.research.dto.ResearchReportDto;
import com.trustlens.integration.research.entity.SourceMatch;
import com.trustlens.integration.research.repository.SourceMatchRepository;
import com.trustlens.investigation.entity.Investigation;
import com.trustlens.investigation.entity.ProcessingStatus;
import com.trustlens.investigation.repository.InvestigationRepository;
import com.trustlens.job.dto.AnalysisJobResponse;
import com.trustlens.job.dto.AnalysisResultResponse;
import com.trustlens.job.entity.*;
import com.trustlens.job.repository.AnalysisJobRepository;
import com.trustlens.job.repository.AnalysisResultRepository;
import com.trustlens.provenance.dto.ProvenanceValidationResult;
import com.trustlens.provenance.entity.ProvenanceEventType;
import com.trustlens.provenance.service.ProvenanceService;
import com.trustlens.storage.StorageService;
import com.trustlens.verification.engine.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class AnalysisJobOrchestrator implements AnalysisJobService {

    private static final Logger log = LoggerFactory.getLogger(AnalysisJobOrchestrator.class);

    private final AnalysisJobRepository jobRepository;
    private final AnalysisResultRepository resultRepository;
    private final InvestigationRepository investigationRepository;
    private final DigitalAssetRepository assetRepository;
    private final EvidenceItemRepository evidenceRepository;
    private final HashVerificationEngine hashEngine;
    private final MetadataExtractionEngine metadataEngine;
    private final PdfSignatureVerificationEngine signatureEngine;
    private final QrCodeVerificationEngine qrEngine;
    private final DocumentComparisonEngine comparisonEngine;
    private final ProvenanceService provenanceService;
    private final EvidenceAssessmentService assessmentService;
    private final AiAnalysisClient aiClient;
    private final ResearchServiceClient researchClient;
    private final StorageService storageService;
    private final SourceMatchRepository sourceMatchRepository;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    @Value("${trustlens.integrations.ai-engine.enabled:true}")
    private boolean aiEngineEnabled;

    @Value("${trustlens.integrations.research-engine.enabled:true}")
    private boolean researchEngineEnabled;

    public AnalysisJobOrchestrator(
            AnalysisJobRepository jobRepository,
            AnalysisResultRepository resultRepository,
            InvestigationRepository investigationRepository,
            DigitalAssetRepository assetRepository,
            EvidenceItemRepository evidenceRepository,
            HashVerificationEngine hashEngine,
            MetadataExtractionEngine metadataEngine,
            PdfSignatureVerificationEngine signatureEngine,
            QrCodeVerificationEngine qrEngine,
            DocumentComparisonEngine comparisonEngine,
            ProvenanceService provenanceService,
            EvidenceAssessmentService assessmentService,
            AiAnalysisClient aiClient,
            ResearchServiceClient researchClient,
            StorageService storageService,
            SourceMatchRepository sourceMatchRepository,
            AuditService auditService,
            ObjectMapper objectMapper) {
        this.jobRepository = jobRepository;
        this.resultRepository = resultRepository;
        this.investigationRepository = investigationRepository;
        this.assetRepository = assetRepository;
        this.evidenceRepository = evidenceRepository;
        this.hashEngine = hashEngine;
        this.metadataEngine = metadataEngine;
        this.signatureEngine = signatureEngine;
        this.qrEngine = qrEngine;
        this.comparisonEngine = comparisonEngine;
        this.provenanceService = provenanceService;
        this.assessmentService = assessmentService;
        this.aiClient = aiClient;
        this.researchClient = researchClient;
        this.storageService = storageService;
        this.sourceMatchRepository = sourceMatchRepository;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void createJobsForInvestigation(String investigationId, List<JobType> selectedTypes) {
        Investigation investigation = investigationRepository.findById(investigationId).orElseThrow();
        String assetId = investigation.getAssetId();

        List<JobType> jobsToCreate = (selectedTypes != null && !selectedTypes.isEmpty())
                ? selectedTypes
                : defaultJobsForCategory(investigation);

        for (JobType type : jobsToCreate) {
            AnalysisJob job = new AnalysisJob();
            job.setInvestigation(investigation);
            job.setAssetId(assetId);
            job.setJobType(type);
            job.setStatus(JobStatus.QUEUED);
            jobRepository.save(job);
        }

        investigation.setProcessingStatus(ProcessingStatus.QUEUED);
        investigationRepository.save(investigation);
    }

    private List<JobType> defaultJobsForCategory(Investigation inv) {
        List<JobType> list = new ArrayList<>();
        list.add(JobType.HASH_VERIFICATION);
        list.add(JobType.METADATA_EXTRACTION);
        list.add(JobType.PROVENANCE_VERIFICATION);

        switch (inv.getContentCategory()) {
            case DOCUMENT -> {
                list.add(JobType.SIGNATURE_VERIFICATION);
                list.add(JobType.QR_VERIFICATION);
                if (inv.getReferenceAssetId() != null) {
                    list.add(JobType.REFERENCE_COMPARISON);
                }
                list.add(JobType.DOCUMENT_FORENSIC);
                list.add(JobType.INTERNET_SOURCE_DISCOVERY);
            }
            case IMAGE -> {
                list.add(JobType.QR_VERIFICATION);
                list.add(JobType.IMAGE_FORENSIC);
                list.add(JobType.INTERNET_SOURCE_DISCOVERY);
            }
            case VIDEO -> {
                list.add(JobType.VIDEO_FORENSIC);
                list.add(JobType.INTERNET_SOURCE_DISCOVERY);
            }
            default -> {}
        }
        return list;
    }

    @Scheduled(fixedDelay = 5000)
    public void processPendingJobsScheduled() {
        runPendingJobs();
    }

    @Override
    @Async("jobTaskExecutor")
    public void runPendingJobs() {
        List<AnalysisJob> pendingJobs = jobRepository.findEligiblePendingJobs();
        for (AnalysisJob job : pendingJobs) {
            executeSingleJob(job);
        }
    }

    @Transactional
    public void executeSingleJob(AnalysisJob job) {
        AnalysisJob managedJob = jobRepository.findById(job.getId()).orElse(job);
        managedJob.setStatus(JobStatus.RUNNING);
        managedJob.setStartedAt(Instant.now());
        managedJob = jobRepository.save(managedJob);

        String invId = managedJob.getInvestigation().getId();
        Investigation investigation = investigationRepository.findById(invId).orElseThrow();
        investigation.setProcessingStatus(ProcessingStatus.PROCESSING);
        investigation = investigationRepository.save(investigation);

        DigitalAsset asset = assetRepository.findById(managedJob.getAssetId()).orElse(null);
        DigitalAsset referenceAsset = (investigation.getReferenceAssetId() != null)
                ? assetRepository.findById(investigation.getReferenceAssetId()).orElse(null)
                : null;

        if (asset == null) {
            markJobFailed(managedJob, "Associated digital asset not found: " + managedJob.getAssetId());
            return;
        }

        byte[] fileBytes = null;
        try (InputStream stream = storageService.retrieve(asset.getStorageKey())) {
            fileBytes = stream.readAllBytes();
        } catch (Exception e) {
            log.warn("Could not read asset binary stream for job {}: {}", job.getId(), e.getMessage());
        }

        try {
            AnalysisResult result = new AnalysisResult();
            result.setJob(managedJob);
            result.setInvestigationId(investigation.getId());

            switch (managedJob.getJobType()) {
                case HASH_VERIFICATION -> {
                    HashVerificationEngine.HashVerificationOutput out = hashEngine.verify(investigation, asset, referenceAsset);
                    result.setResultStatus("SUCCESS");
                    result.setResultDataJson(objectMapper.writeValueAsString(out));
                }
                case METADATA_EXTRACTION -> {
                    var meta = metadataEngine.extract(investigation, asset);
                    result.setResultStatus("SUCCESS");
                    result.setResultDataJson(meta.getExtractedFieldsJson());
                }
                case SIGNATURE_VERIFICATION -> {
                    var sig = signatureEngine.verify(investigation, asset);
                    result.setResultStatus(sig.signaturesPresent() ? "SUCCESS" : "SKIPPED");
                    result.setResultDataJson(objectMapper.writeValueAsString(sig));
                }
                case QR_VERIFICATION -> {
                    var qr = qrEngine.extract(investigation, asset);
                    result.setResultStatus(qr.qrPresent() ? "SUCCESS" : "SKIPPED");
                    result.setResultDataJson(objectMapper.writeValueAsString(qr));
                }
                case REFERENCE_COMPARISON -> {
                    var comp = comparisonEngine.compare(investigation, asset, referenceAsset);
                    result.setResultStatus("SUCCESS");
                    result.setResultDataJson(objectMapper.writeValueAsString(comp));
                }
                case PROVENANCE_VERIFICATION -> {
                    ProvenanceValidationResult val = provenanceService.validateProvenanceChain(asset.getId());
                    result.setResultStatus(val.isValid() ? "SUCCESS" : "FAILED");
                    result.setResultDataJson(objectMapper.writeValueAsString(val));

                    EvidenceItem evidence = new EvidenceItem();
                    evidence.setInvestigation(investigation);
                    evidence.setCategory(EvidenceCategory.PROVENANCE);
                    evidence.setSource("ProvenanceEngine");
                    evidence.setFinding(val.details());
                    evidence.setVerificationStatus(val.isValid() ? "VERIFIED" : "CONFLICT");
                    evidence.setReferenceTrustLevel(ReferenceTrustLevel.INDEPENDENT_VERIFIED);
                    evidence.setLimitations("Validates application-layer cryptographic hash chaining of registered asset events.");
                    evidenceRepository.save(evidence);
                }
                case IMAGE_FORENSIC, VIDEO_FORENSIC, AUDIO_FORENSIC, DOCUMENT_FORENSIC, OCR_EXTRACTION -> {
                    if (fileBytes != null && fileBytes.length > 0) {
                        executeForensicJob(managedJob, result, investigation, asset, referenceAsset, fileBytes);
                    } else {
                        result.setResultStatus("SERVICE_UNAVAILABLE");
                        result.setResultDataJson("{\"status\":\"UNAVAILABLE\",\"message\":\"Asset binary unavailable for forensic extraction.\"}");
                    }
                }
                case INTERNET_SOURCE_DISCOVERY -> {
                    executeInternetResearchJob(managedJob, result, investigation, asset, referenceAsset, fileBytes);
                }
            }

            resultRepository.save(result);
            managedJob.setStatus(JobStatus.COMPLETED);
            managedJob.setCompletedAt(Instant.now());
            jobRepository.save(managedJob);

            checkAndFinalizeInvestigation(investigation.getId());

        } catch (Exception e) {
            log.error("Execution error on job {} ({}): {}", managedJob.getId(), managedJob.getJobType(), e.getMessage());
            markJobFailed(managedJob, e.getMessage());
        }
    }

    private void executeForensicJob(
            AnalysisJob job,
            AnalysisResult result,
            Investigation investigation,
            DigitalAsset asset,
            DigitalAsset referenceAsset,
            byte[] fileBytes) {
        if (!aiClient.isAvailable()) {
            result.setResultStatus("SERVICE_UNAVAILABLE");
            result.setResultDataJson("{\"status\":\"UNAVAILABLE\",\"message\":\"AI forensic engine is currently unconfigured or unreachable. No synthetic forensic data generated.\"}");
            return;
        }

        try {
            String refHash = referenceAsset != null ? referenceAsset.getSha256Hash() : null;
            AiForensicReport report = switch (job.getJobType()) {
                case IMAGE_FORENSIC -> aiClient.analyzeImage(fileBytes, asset.getOriginalFilename(), asset.getMimeType(), asset.getId(), refHash);
                case VIDEO_FORENSIC -> aiClient.analyzeVideo(fileBytes, asset.getOriginalFilename(), asset.getMimeType(), asset.getId(), refHash);
                case DOCUMENT_FORENSIC -> aiClient.analyzeDocument(fileBytes, asset.getOriginalFilename(), asset.getMimeType(), asset.getId(), refHash);
                default -> aiClient.analyzeAuto(fileBytes, asset.getOriginalFilename(), asset.getMimeType(), asset.getId(), refHash);
            };

            result.setResultStatus("SUCCESS");
            result.setResultDataJson(objectMapper.writeValueAsString(report));
            result.setModelInfoJson("{\"service\":\"TrustLens AI Forensic Engine\",\"version\":\"1.0.0\"}");

            // Collect individual findings
            if (report.individualFindings() != null) {
                for (var finding : report.individualFindings()) {
                    EvidenceItem item = new EvidenceItem();
                    item.setInvestigation(investigation);
                    item.setCategory(EvidenceCategory.FORENSIC);
                    item.setSource("AI Forensic Engine: " + finding.technique());
                    item.setFinding(finding.details() != null ? finding.details() : finding.technique());

                    String st = "UNVERIFIED";
                    if (finding.status() != null) {
                        String s = finding.status().toUpperCase();
                        if (s.contains("SUSPICIOUS") || s.contains("TAMPER") || s.contains("MANIPULAT")) {
                            st = "CONFLICT";
                        } else if (s.contains("NORMAL") || s.contains("AUTHENTIC") || s.contains("PASS")) {
                            st = "VERIFIED";
                        }
                    }
                    item.setVerificationStatus(st);
                    item.setReferenceTrustLevel(ReferenceTrustLevel.INDEPENDENT_VERIFIED);
                    if (finding.confidenceMetric() != null) {
                        try {
                            item.setSupportingDetailsJson(objectMapper.writeValueAsString(finding.confidenceMetric()));
                        } catch (Exception ignored) {
                            item.setSupportingDetailsJson(String.valueOf(finding.confidenceMetric()));
                        }
                    }
                    if (report.analysisLimitations() != null && !report.analysisLimitations().isEmpty()) {
                        item.setLimitations(String.join("; ", report.analysisLimitations()));
                    }
                    evidenceRepository.save(item);
                }
            }

            // Overall assessment
            if (report.overallAssessment() != null) {
                EvidenceItem overall = new EvidenceItem();
                overall.setInvestigation(investigation);
                overall.setCategory(EvidenceCategory.FORENSIC);
                overall.setSource("AI Forensic Engine: Overall Assessment");
                overall.setFinding(report.overallAssessment().verdict() + ": " + (report.overallAssessment().summary() != null ? report.overallAssessment().summary() : ""));

                String verdict = report.overallAssessment().verdict();
                String st = "UNVERIFIED";
                if (verdict != null) {
                    String v = verdict.toUpperCase();
                    if (v.contains("TAMPER") || v.contains("MANIPULAT") || v.contains("MISMATCH")) {
                        st = "CONFLICT";
                    } else if (v.contains("AUTHENTIC") || v.contains("NO_TAMPER")) {
                        st = "VERIFIED";
                    }
                }
                overall.setVerificationStatus(st);
                overall.setReferenceTrustLevel(ReferenceTrustLevel.INDEPENDENT_VERIFIED);
                if (report.overallAssessment().caveats() != null && !report.overallAssessment().caveats().isEmpty()) {
                    overall.setLimitations(String.join("; ", report.overallAssessment().caveats()));
                }
                evidenceRepository.save(overall);
            }
        } catch (Exception e) {
            log.error("AI forensic analysis invocation failed for job {}: {}", job.getId(), e.getMessage());
            result.setResultStatus("SERVICE_UNAVAILABLE");
            result.setResultDataJson(String.format("{\"status\":\"UNAVAILABLE\",\"message\":\"AI forensic engine invocation failed: %s\"}", e.getMessage().replace("\"", "'")));
        }
    }

    private void executeInternetResearchJob(
            AnalysisJob job,
            AnalysisResult result,
            Investigation investigation,
            DigitalAsset asset,
            DigitalAsset referenceAsset,
            byte[] fileBytes) {
        if (!researchClient.isAvailable()) {
            result.setResultStatus("SERVICE_UNAVAILABLE");
            result.setResultDataJson("{\"status\":\"UNAVAILABLE\",\"message\":\"Research engine is currently unconfigured or unreachable. No synthetic internet discovery data generated.\"}");
            return;
        }

        try {
            ResearchReportDto report;
            if (fileBytes != null && fileBytes.length > 0) {
                report = switch (asset.getFileType()) {
                    case IMAGE -> researchClient.researchImage(fileBytes, asset.getOriginalFilename(), asset.getMimeType(), asset.getId(), investigation.getTitle(), null, null, null, 10);
                    case VIDEO -> researchClient.researchVideo(fileBytes, asset.getOriginalFilename(), asset.getMimeType(), asset.getId(), investigation.getTitle(), 10);
                    case DOCUMENT -> researchClient.researchDocument(fileBytes, asset.getOriginalFilename(), asset.getMimeType(), asset.getId(), investigation.getTitle(), null, null, null, true, 10);
                    default -> researchClient.researchText(investigation.getUserClaimContext() != null ? investigation.getUserClaimContext() : investigation.getTitle(), investigation.getTitle(), asset.getId(), 10);
                };
            } else {
                report = researchClient.researchText(investigation.getUserClaimContext() != null ? investigation.getUserClaimContext() : investigation.getTitle(), investigation.getTitle(), asset.getId(), 10);
            }

            result.setResultStatus("SUCCESS");
            result.setResultDataJson(objectMapper.writeValueAsString(report));
            result.setModelInfoJson("{\"service\":\"TrustLens Research & Provenance Engine\",\"version\":\"1.0.0\"}");

            // Store discovered sources
            if (report.sources() != null) {
                for (var s : report.sources()) {
                    SourceMatch sm = new SourceMatch();
                    sm.setInvestigationId(investigation.getId());
                    sm.setAssetId(asset.getId());
                    sm.setSourceUrl(s.url());
                    sm.setTitle(s.title());
                    sm.setPublisher(s.domain());
                    sm.setSimilarityScore(s.relevanceScore());
                    sm.setMatchContext(s.snippet());
                    sm.setSourceTrustLevel(Boolean.TRUE.equals(s.isOfficialDomain()) ? "AUTHORITATIVE_ISSUER" : "UNKNOWN");
                    sourceMatchRepository.save(sm);
                }
            }

            // Supporting evidence
            if (report.supportingEvidence() != null) {
                for (var se : report.supportingEvidence()) {
                    EvidenceItem item = new EvidenceItem();
                    item.setInvestigation(investigation);
                    item.setCategory(EvidenceCategory.INTERNET_SOURCE);
                    item.setSource(se.sourceUrl() != null ? se.sourceUrl() : "ResearchEngine");
                    item.setFinding(se.claimOrObservation() + " - " + se.reasoning());
                    item.setVerificationStatus("VERIFIED");
                    item.setReferenceTrustLevel(ReferenceTrustLevel.INDEPENDENT_VERIFIED);
                    evidenceRepository.save(item);
                }
            }

            // Conflicting evidence
            if (report.conflictingEvidence() != null) {
                for (var ce : report.conflictingEvidence()) {
                    EvidenceItem item = new EvidenceItem();
                    item.setInvestigation(investigation);
                    item.setCategory(EvidenceCategory.INTERNET_SOURCE);
                    item.setSource(ce.sourceUrl() != null ? ce.sourceUrl() : "ResearchEngine");
                    item.setFinding(ce.claimOrObservation() + " - " + ce.reasoning());
                    item.setVerificationStatus("CONFLICT");
                    item.setReferenceTrustLevel(ReferenceTrustLevel.INDEPENDENT_VERIFIED);
                    evidenceRepository.save(item);
                }
            }

            // Overall research assessment
            if (report.overallAssessment() != null) {
                EvidenceItem overall = new EvidenceItem();
                overall.setInvestigation(investigation);
                overall.setCategory(EvidenceCategory.INTERNET_SOURCE);
                overall.setSource("Research Engine: Overall Assessment");
                overall.setFinding(report.overallAssessment().status() + ": " + (report.overallAssessment().summary() != null ? report.overallAssessment().summary() : ""));

                String status = report.overallAssessment().status();
                String st = "UNVERIFIED";
                if ("CONFLICT".equalsIgnoreCase(status)) {
                    st = "CONFLICT";
                } else if ("VERIFIED".equalsIgnoreCase(status) || "CORROBORATED".equalsIgnoreCase(status)) {
                    st = "VERIFIED";
                }
                overall.setVerificationStatus(st);
                overall.setReferenceTrustLevel(ReferenceTrustLevel.INDEPENDENT_VERIFIED);
                if (report.overallAssessment().limitations() != null && !report.overallAssessment().limitations().isEmpty()) {
                    overall.setLimitations(String.join("; ", report.overallAssessment().limitations()));
                }
                evidenceRepository.save(overall);
            }
        } catch (Exception e) {
            log.error("Research engine invocation failed for job {}: {}", job.getId(), e.getMessage());
            result.setResultStatus("SERVICE_UNAVAILABLE");
            result.setResultDataJson(String.format("{\"status\":\"UNAVAILABLE\",\"message\":\"Research engine invocation failed: %s\"}", e.getMessage().replace("\"", "'")));
        }
    }

    private void markJobFailed(AnalysisJob job, String reason) {
        job.setRetryCount(job.getRetryCount() + 1);
        job.setFailureReason(reason);
        if (job.getRetryCount() >= job.getMaxRetries()) {
            job.setStatus(JobStatus.FAILED);
            job.setCompletedAt(Instant.now());
        } else {
            job.setStatus(JobStatus.QUEUED);
        }
        jobRepository.save(job);
        checkAndFinalizeInvestigation(job.getInvestigation().getId());
    }

    private void checkAndFinalizeInvestigation(String investigationId) {
        Investigation inv = investigationRepository.findById(investigationId).orElse(null);
        if (inv == null) return;

        List<AnalysisJob> allJobs = jobRepository.findByInvestigationIdOrderByCreatedAtAsc(investigationId);
        boolean anyRunningOrQueued = allJobs.stream().anyMatch(j -> j.getStatus() == JobStatus.QUEUED || j.getStatus() == JobStatus.RUNNING);

        if (!anyRunningOrQueued) {
            boolean anyFailed = allJobs.stream().anyMatch(j -> j.getStatus() == JobStatus.FAILED);
            var assessment = assessmentService.evaluate(inv);

            inv.setAuthenticityAssessment(assessment.assessment());
            inv.setAssessmentSummary(assessment.assessmentSummary());
            inv.setProcessingStatus(anyFailed ? ProcessingStatus.PARTIALLY_COMPLETED : ProcessingStatus.COMPLETED);
            investigationRepository.save(inv);

            // Record provenance event
            try {
                DigitalAsset asset = assetRepository.findById(inv.getAssetId()).orElse(null);
                if (asset != null) {
                    provenanceService.recordEvent(
                            asset.getId(),
                            null,
                            inv.getOwnerId(),
                            ProvenanceEventType.ANALYSIS_COMPLETED,
                            "Investigation [" + inv.getId() + "] completed with verdict: " + assessment.assessment(),
                            null,
                            asset.getSha256Hash(),
                            inv.getId()
                    );
                }
            } catch (Exception e) {
                log.warn("Failed to record provenance event on investigation finalization: {}", e.getMessage());
            }

            // Record audit log
            auditService.logAction(
                    inv.getOwnerId(),
                    "INVESTIGATION_FINALIZED",
                    "INVESTIGATION",
                    inv.getId(),
                    "SUCCESS",
                    "{\"assessment\":\"" + assessment.assessment() + "\",\"status\":\"" + inv.getProcessingStatus() + "\"}"
            );

            log.info("Investigation [{}] finalized: Assessment={}, Status={}", inv.getId(), assessment.assessment(), inv.getProcessingStatus());
        }
    }

    @Override
    @Transactional
    public void retryJob(String jobId) {
        AnalysisJob job = jobRepository.findById(jobId).orElseThrow();
        job.setStatus(JobStatus.QUEUED);
        job.setRetryCount(0);
        job.setFailureReason(null);
        jobRepository.save(job);
        runPendingJobs();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AnalysisJobResponse> getJobsForInvestigation(String investigationId) {
        return jobRepository.findByInvestigationIdOrderByCreatedAtAsc(investigationId).stream()
                .map(AnalysisJobResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AnalysisResultResponse> getResultsForInvestigation(String investigationId) {
        return resultRepository.findByInvestigationIdOrderByCreatedAtAsc(investigationId).stream()
                .map(AnalysisResultResponse::from)
                .toList();
    }
}
