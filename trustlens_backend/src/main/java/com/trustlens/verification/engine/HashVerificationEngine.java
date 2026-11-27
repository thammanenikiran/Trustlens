package com.trustlens.verification.engine;

import com.trustlens.asset.entity.DigitalAsset;
import com.trustlens.asset.repository.DigitalAssetRepository;
import com.trustlens.evidence.entity.EvidenceCategory;
import com.trustlens.evidence.entity.EvidenceItem;
import com.trustlens.evidence.entity.ReferenceTrustLevel;
import com.trustlens.evidence.repository.EvidenceItemRepository;
import com.trustlens.investigation.entity.Investigation;
import com.trustlens.issuer.entity.TrustedDocument;
import com.trustlens.issuer.entity.TrustedDocumentStatus;
import com.trustlens.issuer.repository.TrustedDocumentRepository;
import com.trustlens.storage.StorageService;
import com.trustlens.util.CryptoUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.Optional;

@Component
public class HashVerificationEngine {

    private static final Logger log = LoggerFactory.getLogger(HashVerificationEngine.class);

    private final DigitalAssetRepository assetRepository;
    private final TrustedDocumentRepository trustedDocumentRepository;
    private final EvidenceItemRepository evidenceRepository;
    private final StorageService storageService;

    public HashVerificationEngine(
            DigitalAssetRepository assetRepository,
            TrustedDocumentRepository trustedDocumentRepository,
            EvidenceItemRepository evidenceRepository,
            StorageService storageService) {
        this.assetRepository = assetRepository;
        this.trustedDocumentRepository = trustedDocumentRepository;
        this.evidenceRepository = evidenceRepository;
        this.storageService = storageService;
    }

    public record HashVerificationOutput(
            boolean matchFound,
            String submittedHash,
            String referenceHash,
            String referenceSource,
            ReferenceTrustLevel trustLevel,
            String summary
    ) {}

    public HashVerificationOutput verify(Investigation investigation, DigitalAsset asset, DigitalAsset referenceAsset) {
        String submittedHash = asset.getSha256Hash();

        // 1. Verify against official trusted document registry first (highest trust)
        Optional<TrustedDocument> trustedDocOpt = trustedDocumentRepository.findBySha256HashAndStatus(
                submittedHash, TrustedDocumentStatus.ACTIVE
        );

        if (trustedDocOpt.isPresent()) {
            TrustedDocument doc = trustedDocOpt.get();
            String summary = String.format("Exact cryptographic SHA-256 byte-level match found in authoritative registry registered by %s (Doc ID: %s).",
                    doc.getOrganization().getName(), doc.getDocumentIdentifier());

            if (investigation != null) {
                EvidenceItem evidence = new EvidenceItem();
                evidence.setInvestigation(investigation);
                evidence.setCategory(EvidenceCategory.CRYPTOGRAPHIC);
                evidence.setSource("TrustedDocumentRegistry");
                evidence.setFinding(summary);
                evidence.setVerificationStatus("VERIFIED");
                evidence.setReferenceTrustLevel(ReferenceTrustLevel.AUTHORITATIVE_ISSUER);
                evidence.setSupportingDetailsJson(String.format("{\"submittedHash\":\"%s\",\"referenceHash\":\"%s\",\"orgId\":\"%s\",\"docId\":\"%s\"}",
                        submittedHash, doc.getSha256Hash(), doc.getOrganization().getId(), doc.getId()));
                evidence.setLimitations("Hash match confirms bit-level identity with registered document; does not independently verify physical truth outside registry bounds.");
                evidenceRepository.save(evidence);
            }

            return new HashVerificationOutput(true, submittedHash, doc.getSha256Hash(), "TrustedDocumentRegistry: " + doc.getOrganization().getName(), ReferenceTrustLevel.AUTHORITATIVE_ISSUER, summary);
        }

        // 2. Verify against user-provided reference asset if supplied
        if (referenceAsset != null) {
            String refHash = referenceAsset.getSha256Hash();
            boolean matched = submittedHash.equalsIgnoreCase(refHash);

            String summary = matched
                    ? "Submitted asset SHA-256 hash matches the user-provided reference asset byte-for-byte."
                    : "Cryptographic mismatch: Submitted asset hash differs from the user-provided reference asset.";

            if (investigation != null) {
                EvidenceItem evidence = new EvidenceItem();
                evidence.setInvestigation(investigation);
                evidence.setCategory(EvidenceCategory.CRYPTOGRAPHIC);
                evidence.setSource("UserReferenceAsset: " + referenceAsset.getId());
                evidence.setFinding(summary);
                evidence.setVerificationStatus(matched ? "VERIFIED" : "CONFLICT");
                evidence.setReferenceTrustLevel(ReferenceTrustLevel.UNTRUSTED_USER);
                evidence.setSupportingDetailsJson(String.format("{\"submittedHash\":\"%s\",\"referenceHash\":\"%s\",\"matched\":%b}",
                        submittedHash, refHash, matched));
                evidence.setLimitations("Reference asset was supplied by user and has not been authenticated by an authorized issuer.");
                evidenceRepository.save(evidence);
            }

            return new HashVerificationOutput(matched, submittedHash, refHash, "UserReferenceAsset: " + referenceAsset.getOriginalFilename(), ReferenceTrustLevel.UNTRUSTED_USER, summary);
        }

        // 3. No reference available; record standalone hash fingerprint
        String standaloneSummary = "SHA-256 fingerprint generated: " + submittedHash + ". No matching reference found in active registry.";
        if (investigation != null) {
            EvidenceItem evidence = new EvidenceItem();
            evidence.setInvestigation(investigation);
            evidence.setCategory(EvidenceCategory.CRYPTOGRAPHIC);
            evidence.setSource("CryptographicHasher");
            evidence.setFinding(standaloneSummary);
            evidence.setVerificationStatus("UNVERIFIED");
            evidence.setReferenceTrustLevel(ReferenceTrustLevel.UNKNOWN);
            evidence.setSupportingDetailsJson(String.format("{\"sha256\":\"%s\",\"fileSize\":%d}", submittedHash, asset.getFileSize()));
            evidence.setLimitations("Absence of reference match does not imply illegitimacy or fraud; file may not have been registered in TrustLens.");
            evidenceRepository.save(evidence);
        }

        return new HashVerificationOutput(false, submittedHash, null, "Standalone", ReferenceTrustLevel.UNKNOWN, standaloneSummary);
    }
}
