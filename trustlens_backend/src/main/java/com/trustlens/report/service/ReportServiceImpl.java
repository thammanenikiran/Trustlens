package com.trustlens.report.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustlens.asset.entity.DigitalAsset;
import com.trustlens.asset.repository.DigitalAssetRepository;
import com.trustlens.evidence.dto.EvidenceItemResponse;
import com.trustlens.evidence.repository.EvidenceItemRepository;
import com.trustlens.exception.AccessDeniedException;
import com.trustlens.exception.ResourceNotFoundException;
import com.trustlens.investigation.dto.InvestigationResponse;
import com.trustlens.investigation.entity.Investigation;
import com.trustlens.investigation.entity.ProcessingStatus;
import com.trustlens.investigation.repository.InvestigationRepository;
import com.trustlens.job.dto.AnalysisResultResponse;
import com.trustlens.job.repository.AnalysisResultRepository;
import com.trustlens.provenance.dto.ProvenanceEventResponse;
import com.trustlens.provenance.service.ProvenanceService;
import com.trustlens.report.dto.InvestigationReportDto;
import com.trustlens.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ReportServiceImpl implements ReportService {

    private final InvestigationRepository investigationRepository;
    private final DigitalAssetRepository assetRepository;
    private final EvidenceItemRepository evidenceRepository;
    private final AnalysisResultRepository resultRepository;
    private final ProvenanceService provenanceService;
    private final PdfReportGenerator pdfReportGenerator;
    private final ObjectMapper objectMapper;

    public ReportServiceImpl(
            InvestigationRepository investigationRepository,
            DigitalAssetRepository assetRepository,
            EvidenceItemRepository evidenceRepository,
            AnalysisResultRepository resultRepository,
            ProvenanceService provenanceService,
            PdfReportGenerator pdfReportGenerator,
            ObjectMapper objectMapper) {
        this.investigationRepository = investigationRepository;
        this.assetRepository = assetRepository;
        this.evidenceRepository = evidenceRepository;
        this.resultRepository = resultRepository;
        this.provenanceService = provenanceService;
        this.pdfReportGenerator = pdfReportGenerator;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public InvestigationReportDto buildReport(String investigationId) {
        Investigation inv = investigationRepository.findById(investigationId)
                .orElseThrow(() -> new ResourceNotFoundException("Investigation", "id", investigationId));

        String currentUserId = SecurityUtils.getCurrentUserId();
        if (!inv.getOwnerId().equals(currentUserId) && !SecurityUtils.isAdmin()) {
            throw new AccessDeniedException("Access denied: You do not own investigation " + investigationId);
        }

        DigitalAsset asset = assetRepository.findById(inv.getAssetId())
                .orElseThrow(() -> new ResourceNotFoundException("DigitalAsset", "id", inv.getAssetId()));

        List<EvidenceItemResponse> evidenceItems = evidenceRepository.findByInvestigationIdOrderByCreatedAtAsc(investigationId).stream()
                .map(EvidenceItemResponse::from)
                .toList();

        List<AnalysisResultResponse> results = resultRepository.findByInvestigationIdOrderByCreatedAtAsc(investigationId).stream()
                .map(AnalysisResultResponse::from)
                .toList();

        List<ProvenanceEventResponse> provenanceTimeline = provenanceService.getTimeline(asset.getId());

        boolean isPartial = inv.getProcessingStatus() != ProcessingStatus.COMPLETED;

        List<String> limitations = new ArrayList<>();
        limitations.add("Cryptographic SHA-256 verification confirms bit-level match with references, but cannot alone verify external reality outside registered systems.");
        limitations.add("File metadata may be stripped or spoofed by editing software; metadata is treated as untrusted circumstantial evidence.");
        limitations.add("External AI forensic and internet research engines were not utilized if disabled in system configuration; no simulated results are generated.");

        List<String> nextActions = new ArrayList<>();
        if ("VERIFIED_PROVENANCE".equalsIgnoreCase(inv.getAuthenticityAssessment().name())) {
            nextActions.add("Download and archive verifiable report with registered issuer reference.");
        } else if ("INTEGRITY_MISMATCH".equalsIgnoreCase(inv.getAuthenticityAssessment().name())) {
            nextActions.add("Contact the issuing authority directly to verify candidate file discrepancies.");
        } else {
            nextActions.add("Provide an authorized institutional reference document to establish authoritative provenance.");
        }

        return new InvestigationReportDto(
                UUID.randomUUID().toString(),
                InvestigationResponse.from(inv),
                asset.getOriginalFilename(),
                asset.getSha256Hash(),
                asset.getMimeType(),
                asset.getFileSize(),
                isPartial,
                evidenceItems,
                results,
                provenanceTimeline,
                inv.getAuthenticityAssessment().name(),
                inv.getAssessmentSummary() != null ? inv.getAssessmentSummary() : "Analysis pending or inconclusive.",
                limitations,
                nextActions,
                Instant.now()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] downloadReport(String investigationId, String format) {
        InvestigationReportDto report = buildReport(investigationId);
        String requestedFormat = format != null ? format.toLowerCase() : "pdf";

        switch (requestedFormat) {
            case "pdf" -> {
                return pdfReportGenerator.generatePdfReport(report);
            }
            case "csv" -> {
                StringBuilder csv = new StringBuilder();
                csv.append("Evidence_ID,Category,Source,Status,Trust_Level,Finding\n");
                for (EvidenceItemResponse item : report.evidenceItems()) {
                    csv.append(String.format("\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\"\n",
                            item.id(),
                            item.category(),
                            item.source().replace("\"", "\"\""),
                            item.verificationStatus(),
                            item.referenceTrustLevel(),
                            item.finding().replace("\"", "\"\"")));
                }
                return csv.toString().getBytes(StandardCharsets.UTF_8);
            }
            case "json" -> {
                try {
                    return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(report);
                } catch (Exception e) {
                    throw new RuntimeException("Failed to serialize report JSON: " + e.getMessage());
                }
            }
            default -> throw new IllegalArgumentException("Unsupported report format: " + format + ". Supported: pdf, json, csv.");
        }
    }
}
