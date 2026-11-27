package com.trustlens.report.service;

import com.trustlens.evidence.dto.EvidenceItemResponse;
import com.trustlens.provenance.dto.ProvenanceEventResponse;
import com.trustlens.report.dto.InvestigationReportDto;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Component
public class PdfReportGenerator {

    private static final Logger log = LoggerFactory.getLogger(PdfReportGenerator.class);

    public byte[] generatePdfReport(InvestigationReportDto report) {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            PDType1Font titleFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font bodyFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDType1Font boldFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

            try (PDPageContentStream cs = new PDPageContentStream(document, page)) {
                float y = 800;
                float margin = 50;

                // Title
                cs.beginText();
                cs.setFont(titleFont, 18);
                cs.newLineAtOffset(margin, y);
                cs.showText("TRUSTLENS - INVESTIGATION REPORT");
                cs.endText();
                y -= 25;

                // Tagline
                cs.beginText();
                cs.setFont(bodyFont, 9);
                cs.newLineAtOffset(margin, y);
                cs.showText("Provenance Not Detection | Trace the Origin. Verify the Evidence. Establish Trust.");
                cs.endText();
                y -= 25;

                // Divider line
                cs.moveTo(margin, y);
                cs.lineTo(545, y);
                cs.stroke();
                y -= 20;

                // Investigation metadata
                y = drawTextLine(cs, boldFont, 11, "Investigation ID: ", margin, y);
                y = drawTextLine(cs, bodyFont, 11, report.investigation().id(), margin + 120, y + 14);

                y = drawTextLine(cs, boldFont, 11, "Title: ", margin, y);
                y = drawTextLine(cs, bodyFont, 11, report.investigation().title(), margin + 120, y + 14);

                y = drawTextLine(cs, boldFont, 11, "File Name: ", margin, y);
                y = drawTextLine(cs, bodyFont, 11, report.submittedFilename(), margin + 120, y + 14);

                y = drawTextLine(cs, boldFont, 11, "SHA-256 Hash: ", margin, y);
                y = drawTextLine(cs, bodyFont, 9, report.submittedSha256(), margin + 120, y + 14);

                y = drawTextLine(cs, boldFont, 11, "MIME / Size: ", margin, y);
                y = drawTextLine(cs, bodyFont, 11, report.submittedMimeType() + " | " + report.submittedFileSize() + " bytes", margin + 120, y + 14);

                y = drawTextLine(cs, boldFont, 11, "Assessment: ", margin, y);
                y = drawTextLine(cs, boldFont, 12, report.authenticityAssessment(), margin + 120, y + 14);

                y -= 10;
                y = drawTextLine(cs, boldFont, 11, "Assessment Summary: ", margin, y);
                y = drawTextLine(cs, bodyFont, 10, truncate(report.assessmentSummary(), 80), margin, y);

                y -= 15;
                cs.moveTo(margin, y);
                cs.lineTo(545, y);
                cs.stroke();
                y -= 20;

                // Section: Evidence Items
                y = drawTextLine(cs, titleFont, 13, "Collected Evidence Findings (" + report.evidenceItems().size() + ")", margin, y);
                y -= 5;

                for (EvidenceItemResponse item : report.evidenceItems()) {
                    if (y < 120) break; // Keep within single-page safe margin for summary
                    String itemLine = String.format("[%s] %s: %s", item.category(), item.verificationStatus(), truncate(item.finding(), 65));
                    y = drawTextLine(cs, bodyFont, 9, itemLine, margin, y);
                }

                y -= 15;
                cs.moveTo(margin, y);
                cs.lineTo(545, y);
                cs.stroke();
                y -= 20;

                // Section: Provenance Timeline
                y = drawTextLine(cs, titleFont, 13, "Tamper-Evident Provenance Events (" + report.provenanceTimeline().size() + ")", margin, y);
                y -= 5;

                for (ProvenanceEventResponse event : report.provenanceTimeline()) {
                    if (y < 80) break;
                    String pLine = String.format("Seq %d: %s (Prev: %s... -> Hash: %s...)",
                            event.sequenceNumber(), event.eventType(),
                            event.previousEventHash().substring(0, 8),
                            event.currentEventHash().substring(0, 8));
                    y = drawTextLine(cs, bodyFont, 8, pLine, margin, y);
                }

                // Footer
                cs.beginText();
                cs.setFont(bodyFont, 8);
                cs.newLineAtOffset(margin, 35);
                cs.showText("Report generated at " + report.generatedAt() + " UTC by TrustLens Authentication System. Confidential.");
                cs.endText();
            }

            document.save(baos);
            return baos.toByteArray();
        } catch (IOException e) {
            log.error("Failed to generate PDF report: {}", e.getMessage());
            throw new RuntimeException("PDF report generation failed: " + e.getMessage(), e);
        }
    }

    private float drawTextLine(PDPageContentStream cs, PDType1Font font, float size, String text, float x, float y) throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(cleanText(text));
        cs.endText();
        return y - (size + 4);
    }

    private String cleanText(String text) {
        if (text == null) return "";
        return text.replaceAll("[\\r\\n]", " ").replaceAll("[^\\x20-\\x7E]", "?");
    }

    private String truncate(String text, int max) {
        if (text == null) return "";
        return text.length() > max ? text.substring(0, max - 3) + "..." : text;
    }
}
