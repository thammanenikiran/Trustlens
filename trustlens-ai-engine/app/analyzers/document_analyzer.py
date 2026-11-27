"""Module 3: Document Forensic Analyzer.
Analyzes PDFs and document images (PNG, JPG).
Extracts metadata, renders pages, extracts embedded images, extracts text,
runs Tesseract OCR if available, checks document structural integrity,
identifies font/layout inconsistencies, detects digital signature dictionaries,
and clearly distinguishes signature presence from PKI cryptographic validation.
"""
import re
import difflib
from pathlib import Path
from typing import Dict, Any, List, Optional
import pymupdf  # PyMuPDF
import pytesseract
from PIL import Image

from app.analyzers.base import BaseAnalyzer, AnalysisResult
from app.schemas.common import FindingItem, FindingStatus, EvidenceReference
from app.utils.imaging_utils import pil_to_base64_png, compute_perceptual_hashes
from app.core.config import settings
from app.core.logging import logger


class DocumentAnalyzer(BaseAnalyzer):
    """Forensic analyzer for PDFs and digital document images."""

    def __init__(self):
        # Gracefully verify Tesseract OCR binary availability
        self.ocr_available = False
        try:
            version = pytesseract.get_tesseract_version()
            self.ocr_available = True
            logger.info(f"Tesseract OCR is available (v{version})")
        except Exception:
            self.ocr_available = False
            logger.info("Tesseract OCR binary not found on host; graceful fallback enabled.")

    def analyze(self, file_path: Path, mime_type: str, file_name: str) -> AnalysisResult:
        if mime_type == "application/pdf" or file_name.lower().endswith(".pdf"):
            return self._analyze_pdf(file_path, mime_type, file_name)
        else:
            return self._analyze_document_image(file_path, mime_type, file_name)

    def _analyze_pdf(self, file_path: Path, mime_type: str, file_name: str) -> AnalysisResult:
        findings: List[FindingItem] = []
        evidence_refs: List[EvidenceReference] = []
        techniques_executed: List[str] = []
        limitations: List[str] = []
        unavailable_capabilities: List[str] = []
        extracted_metadata: Dict[str, Any] = {}

        if not self.ocr_available:
            unavailable_capabilities.append("tesseract_ocr (binary not found on host system PATH)")
            limitations.append("Tesseract OCR is unavailable; scanned raster text layers cannot be optically recognized.")

        # Read raw PDF binary to inspect low-level structure (incremental revisions, EOF markers, signatures)
        techniques_executed.append("document_structure_analysis")
        with open(file_path, "rb") as f:
            raw_bytes = f.read()

        eof_count = len(re.findall(rb"%%EOF", raw_bytes))
        has_js = bool(re.search(rb"/JavaScript|/JS\b", raw_bytes))
        has_launch = bool(re.search(rb"/Launch\b", raw_bytes))
        has_embedded_files = bool(re.search(rb"/EmbeddedFiles\b", raw_bytes))

        # 1. Digital Signature Presence Detection
        techniques_executed.append("digital_signature_presence")
        # Search for signature dictionaries in PDF structure
        sig_matches = re.findall(rb"/Type\s*/Sig\b|/Subtype\s*/adbe\.pkcs7\.detached\b", raw_bytes)
        has_byterange = bool(re.search(rb"/ByteRange\b", raw_bytes))
        signature_present = len(sig_matches) > 0 or has_byterange

        extracted_metadata["digital_signature"] = {
            "signature_dictionary_present": signature_present,
            "signature_field_matches": len(sig_matches),
            "byte_range_defined": has_byterange,
            "cryptographic_validity_verified": False,
            "disclaimer": (
                "Digital signature dictionary presence indicates document signing metadata exists. "
                "Factual cryptographic validation and certificate trust chain verification requires "
                "access to an external PKI trust store and OCSP/CRL revocation check."
            )
        }

        if signature_present:
            findings.append(FindingItem(
                technique="digital_signature_presence",
                status=FindingStatus.NORMAL,
                details=(
                    "PDF contains digital signature dictionary structures (/ByteRange and /Sig). "
                    "Signature dictionary is present; external PKI validation is required for trust chain verification."
                ),
                confidence_metric={
                    "signature_dictionary_present": True,
                    "cryptographic_validity_verified": False
                }
            ))
        else:
            findings.append(FindingItem(
                technique="digital_signature_presence",
                status=FindingStatus.NORMAL,
                details="No digital signature dictionaries (/Type /Sig) detected in PDF structure.",
                confidence_metric={"signature_dictionary_present": False}
            ))

        # Open PDF with PyMuPDF
        try:
            doc = pymupdf.open(str(file_path))
        except Exception as e:
            findings.append(FindingItem(
                technique="document_parsing",
                status=FindingStatus.ANOMALOUS,
                details=f"Failed to parse PDF document structure: {str(e)}",
                confidence_metric=None
            ))
            return AnalysisResult(
                file_type=mime_type,
                extracted_metadata=extracted_metadata,
                techniques_executed=techniques_executed,
                findings=findings,
                evidence_references=evidence_refs,
                limitations=limitations,
                unavailable_capabilities=unavailable_capabilities
            )

        try:
            page_count = len(doc)
            extracted_metadata["page_count"] = page_count
            extracted_metadata["pdf_version"] = doc.metadata.get("format", "PDF")
            extracted_metadata["is_encrypted"] = doc.is_encrypted

            # 2. PDF Metadata & Creation vs Modification Discrepancy
            techniques_executed.append("pdf_metadata_extraction")
            meta = doc.metadata or {}
            extracted_metadata["metadata"] = {
                "title": meta.get("title", ""),
                "author": meta.get("author", ""),
                "subject": meta.get("subject", ""),
                "creator": meta.get("creator", ""),
                "producer": meta.get("producer", ""),
                "creation_date": meta.get("creationDate", ""),
                "mod_date": meta.get("modDate", "")
            }

            # Check creation vs modification discrepancies
            creation_d = meta.get("creationDate", "")
            mod_d = meta.get("modDate", "")
            producer_info = meta.get("producer", "")
            creator_info = meta.get("creator", "")

            meta_details = f"PDF Metadata extracted. Producer: '{producer_info}', Creator: '{creator_info}'."
            meta_status = FindingStatus.NORMAL

            if creation_d and mod_d and creation_d != mod_d:
                meta_details += f" Modification date ({mod_d}) differs from creation date ({creation_d}), indicating post-creation revision."
                meta_status = FindingStatus.SUSPICIOUS

            findings.append(FindingItem(
                technique="pdf_metadata_extraction",
                status=meta_status,
                details=meta_details,
                confidence_metric=extracted_metadata["metadata"]
            ))

            # Structure findings (EOF revisions, scripts)
            structure_anomalies = []
            if eof_count > 1:
                structure_anomalies.append(f"{eof_count} incremental revisions detected (multiple %%EOF markers)")
            if has_js:
                structure_anomalies.append("Embedded JavaScript actions detected")
            if has_launch:
                structure_anomalies.append("Embedded Launch actions detected")

            extracted_metadata["structure"] = {
                "incremental_revisions": eof_count,
                "has_javascript": has_js,
                "has_launch_actions": has_launch,
                "has_embedded_files": has_embedded_files
            }

            if structure_anomalies:
                findings.append(FindingItem(
                    technique="document_structure_analysis",
                    status=FindingStatus.SUSPICIOUS,
                    details=f"Structural inconsistencies identified: {'; '.join(structure_anomalies)}.",
                    confidence_metric=extracted_metadata["structure"]
                ))
            else:
                findings.append(FindingItem(
                    technique="document_structure_analysis",
                    status=FindingStatus.NORMAL,
                    details=f"Clean PDF structure: single revision (1 %%EOF marker), no executable script actions.",
                    confidence_metric=extracted_metadata["structure"]
                ))

            # 3. Text & Font Extraction, Layout Inconsistency Analysis
            techniques_executed.append("text_and_font_analysis")
            total_words = 0
            total_chars = 0
            all_fonts = set()
            pages_with_mixed_fonts = 0
            max_pages_to_inspect = min(page_count, settings.MAX_PDF_PAGES)

            for page_idx in range(max_pages_to_inspect):
                page = doc[page_idx]
                text = page.get_text()
                total_chars += len(text)
                total_words += len(text.split())

                # Fonts
                fonts = page.get_fonts()
                font_names = {f[3] for f in fonts if len(f) > 3}
                all_fonts.update(font_names)
                if len(font_names) > 6:
                    pages_with_mixed_fonts += 1

            extracted_metadata["content_metrics"] = {
                "pages_inspected": max_pages_to_inspect,
                "total_characters": total_chars,
                "total_words": total_words,
                "unique_fonts_detected": list(all_fonts)[:20],
                "unique_font_count": len(all_fonts)
            }

            if pages_with_mixed_fonts > 0 and len(all_fonts) > 10:
                findings.append(FindingItem(
                    technique="text_and_font_analysis",
                    status=FindingStatus.SUSPICIOUS,
                    details=(
                        f"Unusually high font diversity ({len(all_fonts)} unique fonts). "
                        f"{pages_with_mixed_fonts} page(s) contain excessive font switching (>6 fonts/page), "
                        "which is a common indicator of localized text splicing or template alteration."
                    ),
                    confidence_metric={"font_count": len(all_fonts), "mixed_pages": pages_with_mixed_fonts}
                ))
            else:
                findings.append(FindingItem(
                    technique="text_and_font_analysis",
                    status=FindingStatus.NORMAL,
                    details=f"Text extracted successfully: {total_words} words across {max_pages_to_inspect} pages. Font usage is consistent.",
                    confidence_metric={"word_count": total_words, "unique_fonts": len(all_fonts)}
                ))

            # 4. Embedded Image Extraction & Forensics
            techniques_executed.append("embedded_image_extraction")
            embedded_image_count = 0
            first_embedded_img_pil = None

            for page_idx in range(min(page_count, 5)):
                page = doc[page_idx]
                images = page.get_images()
                embedded_image_count += len(images)
                if images and first_embedded_img_pil is None:
                    xref = images[0][0]
                    base_image = doc.extract_image(xref)
                    image_bytes = base_image.get("image")
                    if image_bytes:
                        try:
                            import io
                            first_embedded_img_pil = Image.open(io.BytesIO(image_bytes))
                        except Exception:
                            pass

            extracted_metadata["embedded_images"] = {
                "total_embedded_images": embedded_image_count
            }

            if embedded_image_count > 0:
                findings.append(FindingItem(
                    technique="embedded_image_extraction",
                    status=FindingStatus.NORMAL,
                    details=f"Extracted {embedded_image_count} embedded graphic/image objects from document pages.",
                    confidence_metric={"embedded_image_count": embedded_image_count}
                ))
                if first_embedded_img_pil:
                    hashes = compute_perceptual_hashes(first_embedded_img_pil)
                    evidence_refs.append(EvidenceReference(
                        type="EMBEDDED_IMAGE_PREVIEW",
                        description=f"Primary embedded image object (pHash={hashes['p_hash']})",
                        data=pil_to_base64_png(first_embedded_img_pil, max_dim=400)
                    ))
            else:
                findings.append(FindingItem(
                    technique="embedded_image_extraction",
                    status=FindingStatus.NORMAL,
                    details="Document contains zero embedded raster image objects (pure vector/text layout).",
                    confidence_metric={"embedded_image_count": 0}
                ))

            # 5. Page Rendering & Visual Evidence
            if page_count > 0:
                first_page = doc[0]
                pix = first_page.get_pixmap(dpi=120)
                img_pil = Image.frombytes("RGB", [pix.width, pix.height], pix.samples)
                evidence_refs.append(EvidenceReference(
                    type="PAGE_RENDER",
                    description="Rendered first page layout (120 DPI)",
                    page_number=1,
                    data=pil_to_base64_png(img_pil, max_dim=600)
                ))

            # 6. OCR for Scanned Pages if Text is Empty
            if total_words < 10 and self.ocr_available and page_count > 0:
                techniques_executed.append("tesseract_ocr")
                try:
                    ocr_text = pytesseract.image_to_string(img_pil)
                    extracted_metadata["ocr_character_count"] = len(ocr_text)
                    findings.append(FindingItem(
                        technique="tesseract_ocr",
                        status=FindingStatus.NORMAL,
                        details=f"Scanned document recognized via Tesseract OCR ({len(ocr_text)} characters recognized).",
                        confidence_metric={"ocr_characters": len(ocr_text)}
                    ))
                except Exception as e:
                    logger.warning(f"OCR execution failed: {e}")

        finally:
            doc.close()

        return AnalysisResult(
            file_type=mime_type,
            extracted_metadata=extracted_metadata,
            techniques_executed=techniques_executed,
            findings=findings,
            evidence_references=evidence_refs,
            limitations=limitations,
            unavailable_capabilities=unavailable_capabilities
        )

    def _analyze_document_image(self, file_path: Path, mime_type: str, file_name: str) -> AnalysisResult:
        """Analyze an image uploaded as a document (e.g. scanned certificate, invoice PNG/JPG)."""
        findings: List[FindingItem] = []
        evidence_refs: List[EvidenceReference] = []
        techniques_executed: List[str] = ["document_image_rendering"]
        limitations: List[str] = []
        unavailable_capabilities: List[str] = []
        extracted_metadata: Dict[str, Any] = {"format": "raster_document_image"}

        with Image.open(file_path) as img:
            w, h = img.size
            extracted_metadata["dimensions"] = {"width": w, "height": h}
            evidence_refs.append(EvidenceReference(
                type="PAGE_RENDER",
                description="Document image page render",
                page_number=1,
                data=pil_to_base64_png(img, max_dim=600)
            ))

            # Run OCR if available
            if self.ocr_available:
                techniques_executed.append("tesseract_ocr")
                try:
                    text = pytesseract.image_to_string(img)
                    words = len(text.split())
                    extracted_metadata["ocr_words_detected"] = words
                    findings.append(FindingItem(
                        technique="tesseract_ocr",
                        status=FindingStatus.NORMAL,
                        details=f"OCR extracted {words} words from document image.",
                        confidence_metric={"words_detected": words}
                    ))
                except Exception as e:
                    logger.warning(f"OCR error: {e}")
            else:
                unavailable_capabilities.append("tesseract_ocr (binary not found on host system PATH)")
                limitations.append("Tesseract OCR is not installed; textual contents could not be extracted.")

            # Digital signature check for raster images
            findings.append(FindingItem(
                technique="digital_signature_presence",
                status=FindingStatus.NOT_APPLICABLE,
                details="Raster image formats (PNG/JPG) do not support embedded PDF cryptographic signature dictionaries.",
                confidence_metric={"signature_dictionary_present": False}
            ))

        return AnalysisResult(
            file_type=mime_type,
            extracted_metadata=extracted_metadata,
            techniques_executed=techniques_executed,
            findings=findings,
            evidence_references=evidence_refs,
            limitations=limitations,
            unavailable_capabilities=unavailable_capabilities
        )


def compare_document_texts(text1: str, text2: str) -> Dict[str, Any]:
    """Compare two extracted document texts objectively."""
    norm1 = " ".join(text1.lower().split())
    norm2 = " ".join(text2.lower().split())

    exact_match = (norm1 == norm2)
    seq_ratio = difflib.SequenceMatcher(None, norm1, norm2).ratio()

    tokens1 = set(norm1.split())
    tokens2 = set(norm2.split())
    jaccard = len(tokens1 & tokens2) / max(len(tokens1 | tokens2), 1)

    return {
        "exact_text_match": exact_match,
        "sequence_matcher_ratio": round(seq_ratio, 4),
        "jaccard_token_similarity": round(jaccard, 4),
        "token_count_doc1": len(tokens1),
        "token_count_doc2": len(tokens2)
    }
