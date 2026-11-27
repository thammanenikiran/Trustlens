package com.trustlens.verification.engine;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustlens.asset.entity.DigitalAsset;
import com.trustlens.comparison.entity.DocumentComparison;
import com.trustlens.comparison.repository.DocumentComparisonRepository;
import com.trustlens.evidence.entity.EvidenceCategory;
import com.trustlens.evidence.entity.EvidenceItem;
import com.trustlens.evidence.entity.ReferenceTrustLevel;
import com.trustlens.evidence.repository.EvidenceItemRepository;
import com.trustlens.investigation.entity.Investigation;
import com.trustlens.storage.StorageService;
import org.apache.tika.Tika;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.*;

@Component
public class DocumentComparisonEngine {

    private static final Logger log = LoggerFactory.getLogger(DocumentComparisonEngine.class);

    private final StorageService storageService;
    private final DocumentComparisonRepository comparisonRepository;
    private final EvidenceItemRepository evidenceRepository;
    private final ObjectMapper objectMapper;
    private final Tika tika = new Tika();

    public DocumentComparisonEngine(
            StorageService storageService,
            DocumentComparisonRepository comparisonRepository,
            EvidenceItemRepository evidenceRepository,
            ObjectMapper objectMapper) {
        this.storageService = storageService;
        this.comparisonRepository = comparisonRepository;
        this.evidenceRepository = evidenceRepository;
        this.objectMapper = objectMapper;
    }

    public record ComparisonResult(
            boolean hashMatch,
            int addedLinesCount,
            int removedLinesCount,
            int modifiedLinesCount,
            String summary
    ) {}

    public ComparisonResult compare(Investigation investigation, DigitalAsset submitted, DigitalAsset reference) {
        if (reference == null) {
            return new ComparisonResult(false, 0, 0, 0, "No reference document available for comparison.");
        }

        boolean hashMatch = submitted.getSha256Hash().equalsIgnoreCase(reference.getSha256Hash());

        String submittedText = extractText(submitted);
        String referenceText = extractText(reference);

        List<String> subLines = Arrays.asList(submittedText.split("\\r?\\n"));
        List<String> refLines = Arrays.asList(referenceText.split("\\r?\\n"));

        List<String> added = new ArrayList<>();
        List<String> removed = new ArrayList<>();
        Set<String> refSet = new HashSet<>(refLines);
        Set<String> subSet = new HashSet<>(subLines);

        for (String line : subLines) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty() && !refSet.contains(line)) {
                added.add(trimmed);
            }
        }

        for (String line : refLines) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty() && !subSet.contains(line)) {
                removed.add(trimmed);
            }
        }

        DocumentComparison comp = new DocumentComparison();
        comp.setInvestigationId(investigation != null ? investigation.getId() : null);
        comp.setSubmittedAssetId(submitted.getId());
        comp.setReferenceAssetId(reference.getId());
        comp.setHashMatch(hashMatch);

        try {
            comp.setAddedTextJson(objectMapper.writeValueAsString(added));
            comp.setRemovedTextJson(objectMapper.writeValueAsString(removed));
            comp.setMetadataDiffJson(String.format("{\"submittedMime\":\"%s\",\"referenceMime\":\"%s\",\"submittedSize\":%d,\"referenceSize\":%d}",
                    submitted.getMimeType(), reference.getMimeType(), submitted.getFileSize(), reference.getFileSize()));
        } catch (Exception ignored) {}

        String summary;
        if (hashMatch) {
            summary = "Exact identical document match: Submitted document matches reference document byte-for-byte.";
        } else if (added.isEmpty() && removed.isEmpty()) {
            summary = "Text content matches reference document, although file bytes/metadata differ.";
        } else {
            summary = String.format("Text differences detected against reference: %d lines added, %d lines removed/altered.",
                    added.size(), removed.size());
        }
        comp.setComparisonSummary(summary);
        comp = comparisonRepository.save(comp);

        if (investigation != null) {
            EvidenceItem evidence = new EvidenceItem();
            evidence.setInvestigation(investigation);
            evidence.setCategory(EvidenceCategory.REFERENCE_COMPARISON);
            evidence.setSource("DocumentComparisonEngine: Reference=" + reference.getOriginalFilename());
            evidence.setFinding(summary);
            evidence.setVerificationStatus(hashMatch ? "VERIFIED" : (added.isEmpty() && removed.isEmpty() ? "VERIFIED" : "CONFLICT"));
            evidence.setReferenceTrustLevel(ReferenceTrustLevel.UNTRUSTED_USER);
            evidence.setSupportingDetailsJson(comp.getMetadataDiffJson());
            evidence.setLimitations("Document comparison compares text streams and binary hashes against candidate reference. If reference is unofficial, comparison only proves divergence from reference, not absolute fraud.");
            evidenceRepository.save(evidence);
        }

        return new ComparisonResult(hashMatch, added.size(), removed.size(), 0, summary);
    }

    private String extractText(DigitalAsset asset) {
        try (InputStream stream = storageService.retrieve(asset.getStorageKey())) {
            return tika.parseToString(stream);
        } catch (Exception e) {
            log.error("Failed to extract text from asset {}: {}", asset.getId(), e.getMessage());
            return "";
        }
    }
}
