package com.trustlens.verification.engine;

import com.trustlens.asset.entity.DigitalAsset;
import com.trustlens.evidence.entity.EvidenceCategory;
import com.trustlens.evidence.entity.EvidenceItem;
import com.trustlens.evidence.entity.ReferenceTrustLevel;
import com.trustlens.evidence.repository.EvidenceItemRepository;
import com.trustlens.investigation.entity.Investigation;
import com.trustlens.storage.StorageService;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.PDSignature;
import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cms.CMSSignedData;
import org.bouncycastle.cms.SignerInformation;
import org.bouncycastle.cms.SignerInformationStore;
import org.bouncycastle.cms.jcajce.JcaSimpleSignerInfoVerifierBuilder;
import org.bouncycastle.util.Store;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.Collection;
import java.util.Date;
import java.util.List;

@Component
public class PdfSignatureVerificationEngine {

    private static final Logger log = LoggerFactory.getLogger(PdfSignatureVerificationEngine.class);

    private final StorageService storageService;
    private final EvidenceItemRepository evidenceRepository;

    public PdfSignatureVerificationEngine(StorageService storageService, EvidenceItemRepository evidenceRepository) {
        this.storageService = storageService;
        this.evidenceRepository = evidenceRepository;
    }

    public record SignatureResult(
            boolean signaturesPresent,
            int totalSignatures,
            boolean allSignaturesCryptographicallyValid,
            String signerSummary,
            String limitations
    ) {}

    public SignatureResult verify(Investigation investigation, DigitalAsset asset) {
        if (!"application/pdf".equalsIgnoreCase(asset.getMimeType())) {
            return new SignatureResult(false, 0, false, "Asset is not a PDF; digital signature inspection skipped.", "Not applicable");
        }

        byte[] pdfBytes;
        try (InputStream stream = storageService.retrieve(asset.getStorageKey())) {
            pdfBytes = stream.readAllBytes();
        } catch (Exception e) {
            log.error("Failed to read PDF for signature inspection: {}", e.getMessage());
            return new SignatureResult(false, 0, false, "Failed to read PDF stream: " + e.getMessage(), "I/O Failure");
        }

        try (PDDocument document = Loader.loadPDF(new RandomAccessReadBuffer(pdfBytes))) {
            List<PDSignature> signatures = document.getSignatureDictionaries();
            if (signatures == null || signatures.isEmpty()) {
                String finding = "No digital signatures embedded in PDF document.";
                if (investigation != null) {
                    EvidenceItem evidence = new EvidenceItem();
                    evidence.setInvestigation(investigation);
                    evidence.setCategory(EvidenceCategory.CRYPTOGRAPHIC);
                    evidence.setSource("PdfSignatureVerifier");
                    evidence.setFinding(finding);
                    evidence.setVerificationStatus("UNVERIFIED");
                    evidence.setReferenceTrustLevel(ReferenceTrustLevel.UNKNOWN);
                    evidence.setLimitations("Absence of digital signature does not indicate illegitimacy; many authentic documents are unsigned.");
                    evidenceRepository.save(evidence);
                }

                return new SignatureResult(false, 0, false, finding, "Absence of digital signature does not indicate illegitimacy; many authentic documents are unsigned.");
            }

            int validCount = 0;
            StringBuilder signerNames = new StringBuilder();

            for (PDSignature sig : signatures) {
                try {
                    byte[] contents = sig.getContents(pdfBytes);
                    byte[] signedContent = sig.getSignedContent(pdfBytes);

                    CMSSignedData signedData = new CMSSignedData(new org.bouncycastle.cms.CMSProcessableByteArray(signedContent), contents);
                    Store<X509CertificateHolder> certStore = signedData.getCertificates();
                    SignerInformationStore signers = signedData.getSignerInfos();

                    for (SignerInformation signer : signers.getSigners()) {
                        Collection<X509CertificateHolder> certCollection = certStore.getMatches(signer.getSID());
                        if (!certCollection.isEmpty()) {
                            X509CertificateHolder cert = certCollection.iterator().next();
                            boolean sigValid = signer.verify(new JcaSimpleSignerInfoVerifierBuilder().build(cert));
                            boolean certTimeValid = cert.isValidOn(new Date());

                            if (sigValid) {
                                validCount++;
                                String subject = cert.getSubject().toString();
                                signerNames.append(sig.getName() != null ? sig.getName() : subject).append("; ");
                            }
                        }
                    }
                } catch (Exception sigEx) {
                    log.warn("Error verifying individual PDF signature: {}", sigEx.getMessage());
                }
            }

            boolean allValid = (validCount == signatures.size()) && validCount > 0;
            String finding = String.format("Found %d signature(s), %d cryptographically valid. Signers: %s",
                    signatures.size(), validCount, signerNames.length() > 0 ? signerNames.toString() : "Unknown");
            String limitations = "Cryptographic signature validity verifies byte integrity and certificate math, but does not independently establish that the signer's root CA is in an official state trust store without custom CA trust anchoring.";

            if (investigation != null) {
                EvidenceItem evidence = new EvidenceItem();
                evidence.setInvestigation(investigation);
                evidence.setCategory(EvidenceCategory.CRYPTOGRAPHIC);
                evidence.setSource("PdfSignatureVerifier");
                evidence.setFinding(finding);
                evidence.setVerificationStatus(allValid ? "VERIFIED" : "CONFLICT");
                evidence.setReferenceTrustLevel(allValid ? ReferenceTrustLevel.INDEPENDENT_VERIFIED : ReferenceTrustLevel.UNKNOWN);
                evidence.setSupportingDetailsJson(String.format("{\"totalSignatures\":%d,\"validCount\":%d,\"signers\":\"%s\"}",
                        signatures.size(), validCount, signerNames.toString().replace("\"", "'")));
                evidence.setLimitations(limitations);
                evidenceRepository.save(evidence);
            }

            return new SignatureResult(true, signatures.size(), allValid, finding, limitations);
        } catch (Exception e) {
            log.error("Failed to parse PDF document for signature checking: {}", e.getMessage());
            return new SignatureResult(false, 0, false, "PDF parsing error during signature inspection: " + e.getMessage(), "Corrupt or invalid PDF format");
        }
    }
}
