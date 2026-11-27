package com.trustlens.verification.engine;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.LuminanceSource;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.NotFoundException;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.trustlens.asset.entity.DigitalAsset;
import com.trustlens.asset.entity.FileType;
import com.trustlens.evidence.entity.EvidenceCategory;
import com.trustlens.evidence.entity.EvidenceItem;
import com.trustlens.evidence.entity.ReferenceTrustLevel;
import com.trustlens.evidence.repository.EvidenceItemRepository;
import com.trustlens.investigation.entity.Investigation;
import com.trustlens.storage.StorageService;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.net.URI;

@Component
public class QrCodeVerificationEngine {

    private static final Logger log = LoggerFactory.getLogger(QrCodeVerificationEngine.class);

    private final StorageService storageService;
    private final EvidenceItemRepository evidenceRepository;

    public QrCodeVerificationEngine(StorageService storageService, EvidenceItemRepository evidenceRepository) {
        this.storageService = storageService;
        this.evidenceRepository = evidenceRepository;
    }

    public record QrResult(
            boolean qrPresent,
            String decodedContent,
            String contentType, // URL, PLAIN_TEXT, JSON, NONE
            String summary
    ) {}

    public QrResult extract(Investigation investigation, DigitalAsset asset) {
        BufferedImage image = null;

        try (InputStream stream = storageService.retrieve(asset.getStorageKey())) {
            if (asset.getFileType() == FileType.IMAGE) {
                image = ImageIO.read(stream);
            } else if ("application/pdf".equalsIgnoreCase(asset.getMimeType())) {
                byte[] bytes = stream.readAllBytes();
                try (PDDocument doc = Loader.loadPDF(new RandomAccessReadBuffer(bytes))) {
                    if (doc.getNumberOfPages() > 0) {
                        PDFRenderer renderer = new PDFRenderer(doc);
                        image = renderer.renderImageWithDPI(0, 150); // Safe resolution for QR scanning
                    }
                }
            }
        } catch (Exception e) {
            log.error("Failed to load asset [{}] image stream for QR decode: {}", asset.getId(), e.getMessage());
        }

        if (image == null) {
            return new QrResult(false, null, "NONE", "No visual image buffer could be loaded for QR inspection.");
        }

        try {
            LuminanceSource source = new BufferedImageLuminanceSource(image);
            BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));
            Result result = new MultiFormatReader().decode(bitmap);

            String text = result.getText();
            String contentType = determineContentType(text);
            String finding = String.format("QR code detected and successfully decoded. Content type: %s. Payload: %s",
                    contentType, text.length() > 200 ? text.substring(0, 197) + "..." : text);

            if (investigation != null) {
                EvidenceItem evidence = new EvidenceItem();
                evidence.setInvestigation(investigation);
                evidence.setCategory(EvidenceCategory.METADATA);
                evidence.setSource("ZXingQrEngine");
                evidence.setFinding(finding);
                evidence.setVerificationStatus("VERIFIED");
                evidence.setReferenceTrustLevel(ReferenceTrustLevel.UNKNOWN);
                evidence.setSupportingDetailsJson(String.format("{\"decodedContent\":\"%s\",\"contentType\":\"%s\"}",
                        text.replace("\"", "'").replace("\n", " "), contentType));
                evidence.setLimitations("Decoded QR payload was read from asset pixels; remote URLs are intentionally not fetched automatically to prevent SSRF and tracking vulnerabilities. Distinguish decoded from verified.");
                evidenceRepository.save(evidence);
            }

            return new QrResult(true, text, contentType, finding);
        } catch (NotFoundException e) {
            // No QR code detected
            return new QrResult(false, null, "NONE", "No QR code detected in document/image.");
        } catch (Exception e) {
            log.warn("QR decoding error on asset {}: {}", asset.getId(), e.getMessage());
            return new QrResult(false, null, "NONE", "QR extraction encountered error: " + e.getMessage());
        }
    }

    private String determineContentType(String text) {
        if (text == null) return "NONE";
        String trimmed = text.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return "URL";
        }
        if ((trimmed.startsWith("{") && trimmed.endsWith("}")) || (trimmed.startsWith("[") && trimmed.endsWith("]"))) {
            return "JSON";
        }
        return "PLAIN_TEXT";
    }
}
