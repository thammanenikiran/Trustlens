"""Hash verification, provenance checking, and media comparison service."""
import time
from pathlib import Path
from typing import Optional, Tuple, Dict, Any, List
import cv2
import numpy as np
from PIL import Image
import imagehash
from skimage.metrics import structural_similarity as ssim
import pymupdf

from app.utils.file_utils import compute_sha256_stream, detect_file_type_from_bytes
from app.analyzers.document_analyzer import compare_document_texts
from app.schemas.common import (
    ProvenanceStatus,
    HashVerificationResponse,
    ImageComparisonResponse,
    DocumentComparisonResponse,
    ReferenceIntegrityResult
)
from app.core.logging import logger


class HashService:
    """Service for cryptographic hashing, reference verification, and pairwise comparison."""

    @staticmethod
    def verify_hash(
        file_path: Path,
        reference_hash: Optional[str] = None
    ) -> HashVerificationResponse:
        """Stream compute SHA-256 and evaluate against reference hash."""
        computed_sha = compute_sha256_stream(file_path)
        file_size = file_path.stat().st_size
        
        with open(file_path, "rb") as f:
            header_sample = f.read(2048)
        mime_type, _ = detect_file_type_from_bytes(header_sample, file_path.name)

        if reference_hash:
            clean_ref = reference_hash.strip().lower()
            is_match = (computed_sha == clean_ref)
            if is_match:
                status = ProvenanceStatus.VERIFIED_EXACT_MATCH
                msg = "Computed SHA-256 exactly matches trusted reference hash. Bit-level integrity verified."
            else:
                status = ProvenanceStatus.HASH_MISMATCH
                msg = "Computed SHA-256 differs from supplied reference hash. File payload has been modified or originates from a different source."
        else:
            is_match = None
            status = ProvenanceStatus.UNVERIFIED_NO_REFERENCE
            msg = "SHA-256 computed successfully. No reference hash supplied; provenance remains unverified (not an indication of falsification)."

        return HashVerificationResponse(
            computed_sha256=computed_sha,
            file_size_bytes=file_size,
            detected_mime_type=mime_type,
            reference_hash=reference_hash,
            is_match=is_match,
            provenance_status=status,
            message=msg
        )

    @staticmethod
    def build_reference_integrity_result(
        computed_hash: str,
        reference_hash: Optional[str] = None
    ) -> ReferenceIntegrityResult:
        """Generate structured provenance evaluation for the final report."""
        if reference_hash:
            clean_ref = reference_hash.strip().lower()
            matches = (computed_hash == clean_ref)
            if matches:
                status = ProvenanceStatus.VERIFIED_EXACT_MATCH
                note = "Cryptographic integrity verified against supplied trusted reference hash."
            else:
                status = ProvenanceStatus.HASH_MISMATCH
                note = "Computed cryptographic hash does not match supplied reference baseline."
            return ReferenceIntegrityResult(
                reference_hash_provided=reference_hash,
                computed_hash=computed_hash,
                matches_reference=matches,
                provenance_status=status,
                provenance_note=note
            )
        else:
            return ReferenceIntegrityResult(
                reference_hash_provided=None,
                computed_hash=computed_hash,
                matches_reference=None,
                provenance_status=ProvenanceStatus.UNVERIFIED_NO_REFERENCE,
                provenance_note="Unverified provenance (no trusted baseline reference hash supplied). Absence of reference does not imply manipulation."
            )

    @staticmethod
    def compare_images(path1: Path, path2: Path) -> ImageComparisonResponse:
        """Perform exact and perceptual comparison between two images."""
        t_start = time.perf_counter()
        hash1 = compute_sha256_stream(path1)
        hash2 = compute_sha256_stream(path2)
        exact_match = (hash1 == hash2)

        with Image.open(path1) as img1_pil, Image.open(path2) as img2_pil:
            dim1 = list(img1_pil.size)
            dim2 = list(img2_pil.size)
            dims_match = (dim1 == dim2)

            # Perceptual hash difference (Hamming distance)
            phash1 = imagehash.phash(img1_pil)
            phash2 = imagehash.phash(img2_pil)
            phash_diff = phash1 - phash2

            # Resize to common dimensions for SSIM and Histogram comparison
            target_size = (min(dim1[0], dim2[0], 1024), min(dim1[1], dim2[1], 1024))
            img1_resized = img1_pil.convert("RGB").resize(target_size, Image.Resampling.BILINEAR)
            img2_resized = img2_pil.convert("RGB").resize(target_size, Image.Resampling.BILINEAR)

            arr1_gray = cv2.cvtColor(np.array(img1_resized), cv2.COLOR_RGB2GRAY)
            arr2_gray = cv2.cvtColor(np.array(img2_resized), cv2.COLOR_RGB2GRAY)

            # Structural Similarity (SSIM)
            val_ssim, _ = ssim(arr1_gray, arr2_gray, full=True)
            val_ssim = float(val_ssim)

            # Color Histogram Correlation
            hsv1 = cv2.cvtColor(np.array(img1_resized), cv2.COLOR_RGB2HSV)
            hsv2 = cv2.cvtColor(np.array(img2_resized), cv2.COLOR_RGB2HSV)
            hist1 = cv2.calcHist([hsv1], [0, 1], None, [30, 32], [0, 180, 0, 256])
            hist2 = cv2.calcHist([hsv2], [0, 1], None, [30, 32], [0, 180, 0, 256])
            cv2.normalize(hist1, hist1, alpha=0, beta=1, norm_type=cv2.NORM_MINMAX)
            cv2.normalize(hist2, hist2, alpha=0, beta=1, norm_type=cv2.NORM_MINMAX)
            hist_corr = float(cv2.compareHist(hist1, hist2, cv2.HISTCMP_CORREL))

        # Assessment narrative
        if exact_match:
            assessment = "Identical files: exact cryptographic hash match."
        elif val_ssim > 0.98 and phash_diff <= 2:
            assessment = "Visually identical content with minor re-encoding or metadata differences."
        elif val_ssim > 0.85 or phash_diff <= 10:
            assessment = "Strong structural similarity; possible localized editing, cropping, or compression variance."
        else:
            assessment = "Substantially different image content."

        duration_ms = round((time.perf_counter() - t_start) * 1000, 2)

        return ImageComparisonResponse(
            file1_sha256=hash1,
            file2_sha256=hash2,
            exact_hash_match=exact_match,
            dimensions_match=dims_match,
            file1_dimensions=dim1,
            file2_dimensions=dim2,
            structural_similarity_ssim=round(val_ssim, 4),
            perceptual_hash_difference=int(phash_diff),
            histogram_correlation=round(hist_corr, 4),
            visual_similarity_assessment=assessment,
            processing_duration_ms=duration_ms
        )

    @staticmethod
    def compare_documents(path1: Path, path2: Path) -> DocumentComparisonResponse:
        """Compare two PDF documents across structure and extracted text."""
        t_start = time.perf_counter()
        hash1 = compute_sha256_stream(path1)
        hash2 = compute_sha256_stream(path2)
        exact_match = (hash1 == hash2)

        doc1 = pymupdf.open(str(path1))
        doc2 = pymupdf.open(str(path2))

        try:
            p1_count = len(doc1)
            p2_count = len(doc2)
            struct_diffs = []

            if p1_count != p2_count:
                struct_diffs.append(f"Page count mismatch: Doc1 has {p1_count} pages, Doc2 has {p2_count} pages.")

            # Extract full text
            text1 = " ".join([page.get_text() for page in doc1])
            text2 = " ".join([page.get_text() for page in doc2])

            text_comp = compare_document_texts(text1, text2)

            if doc1.metadata.get("producer") != doc2.metadata.get("producer"):
                struct_diffs.append(f"Producer metadata differs: '{doc1.metadata.get('producer')}' vs '{doc2.metadata.get('producer')}'.")

        finally:
            doc1.close()
            doc2.close()

        duration_ms = round((time.perf_counter() - t_start) * 1000, 2)

        return DocumentComparisonResponse(
            doc1_sha256=hash1,
            doc2_sha256=hash2,
            exact_hash_match=exact_match,
            doc1_page_count=p1_count,
            doc2_page_count=p2_count,
            text_exact_match=text_comp["exact_text_match"],
            text_similarity_ratio=text_comp["sequence_matcher_ratio"],
            jaccard_token_similarity=text_comp["jaccard_token_similarity"],
            structural_differences=struct_diffs,
            processing_duration_ms=duration_ms
        )
