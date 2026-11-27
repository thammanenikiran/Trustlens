import time
import uuid
from pathlib import Path
from typing import Any, Dict, List, Optional

from app.schemas.research import (
    CapabilitiesResponse,
    ReferenceCompareResponse,
    ResearchReport,
    ResearchType,
    SimilarityMeasurement,
)
from app.services.document_research import DocumentResearchService
from app.services.evidence_evaluator import EvidenceEvaluator
from app.services.image_research import ImageResearchService
from app.services.video_research import VideoResearchService
from app.services.web_research import WebResearchService
from app.utils.hashing import compute_sha256_bytes, compute_sha256_file
from app.utils.perceptual_hash import compare_perceptual_hashes, compute_perceptual_hashes
from app.utils.text_matcher import calculate_text_similarity


class ResearchCoordinator:
    """
    Central orchestration service managing multimodal research requests,
    reference comparisons, and dispatching tasks to dedicated services.
    """

    def __init__(self):
        self.web_service = WebResearchService()
        self.image_service = ImageResearchService()
        self.video_service = VideoResearchService()
        self.doc_service = DocumentResearchService()
        self.evaluator = EvidenceEvaluator()

    async def compare_references(
        self,
        candidate_bytes: Optional[bytes] = None,
        reference_bytes: Optional[bytes] = None,
        candidate_path: Optional[Path] = None,
        reference_path: Optional[Path] = None,
        candidate_text: Optional[str] = None,
        reference_text: Optional[str] = None,
        asset_id: Optional[str] = None
    ) -> ReferenceCompareResponse:
        """
        Conducts rigorous comparative analysis between a candidate asset and a reference asset.
        Supports binary (SHA-256, Perceptual Hash) and textual (RapidFuzz) comparisons.
        """
        start_time = time.time()
        comparison_id = str(uuid.uuid4())
        measurements: List[SimilarityMeasurement] = []

        # 1. Textual Comparison
        if candidate_text is not None and reference_text is not None:
            cand_hash = compute_sha256_bytes(candidate_text.encode("utf-8"))
            ref_hash = compute_sha256_bytes(reference_text.encode("utf-8"))
            exact = (cand_hash == ref_hash)

            text_metrics = calculate_text_similarity(candidate_text, reference_text)
            measurements.append(SimilarityMeasurement(
                metric="sha256",
                score=1.0 if exact else 0.0,
                description="Exact SHA-256 string hash comparison",
                is_match=exact
            ))
            measurements.append(SimilarityMeasurement(
                metric="rapidfuzz_ratio",
                score=text_metrics["ratio"],
                description="Levenshtein distance similarity ratio",
                is_match=text_metrics["ratio"] >= 0.85
            ))
            measurements.append(SimilarityMeasurement(
                metric="token_sort_ratio",
                score=text_metrics["token_sort_ratio"],
                description="Token sort ratio (word order invariant)",
                is_match=text_metrics["token_sort_ratio"] >= 0.85
            ))
            measurements.append(SimilarityMeasurement(
                metric="composite_text_similarity",
                score=text_metrics["composite_score"],
                description="Weighted composite text similarity metric",
                is_match=text_metrics["composite_score"] >= 0.85
            ))

            assessment = (
                "Exact textual match verified." if exact else
                f"Text similarity score: {text_metrics['composite_score'] * 100:.1f}%. "
                + ("Substantial text alignment observed." if text_metrics['composite_score'] >= 0.85 else "Significant textual divergence detected.")
            )

            return ReferenceCompareResponse(
                comparison_id=comparison_id,
                asset_id=asset_id,
                exact_hash_match=exact,
                candidate_sha256=cand_hash,
                reference_sha256=ref_hash,
                similarity_measurements=measurements,
                assessment=assessment,
                processing_duration_seconds=round(time.time() - start_time, 3)
            )

        # 2. Binary / File Comparison
        c_bytes = candidate_bytes
        if c_bytes is None and candidate_path and candidate_path.is_file():
            c_bytes = candidate_path.read_bytes()

        r_bytes = reference_bytes
        if r_bytes is None and reference_path and reference_path.is_file():
            r_bytes = reference_path.read_bytes()

        if not c_bytes:
            raise ValueError("No candidate content provided for reference comparison.")

        cand_sha256 = compute_sha256_bytes(c_bytes)
        ref_sha256 = compute_sha256_bytes(r_bytes) if r_bytes else None
        exact = (cand_sha256 == ref_sha256) if ref_sha256 else False

        measurements.append(SimilarityMeasurement(
            metric="sha256",
            score=1.0 if exact else 0.0,
            description="Cryptographic SHA-256 byte comparison",
            is_match=exact
        ))

        # Check for image perceptual hashing
        if r_bytes:
            c_phash, _, _ = compute_perceptual_hashes(c_bytes)
            r_phash, _, _ = compute_perceptual_hashes(r_bytes)
            if c_phash and r_phash:
                phash_sim = compare_perceptual_hashes(c_phash, r_phash)
                measurements.append(SimilarityMeasurement(
                    metric="phash_similarity",
                    score=phash_sim,
                    description=f"Perceptual hash comparison ({c_phash} vs {r_phash})",
                    is_match=phash_sim >= 0.85
                ))

        assessment = (
            "Exact bit-for-bit cryptographic match verified." if exact else
            ("Reference provided does not match candidate." if ref_sha256 else "Candidate hashed; no reference bytes provided.")
        )

        return ReferenceCompareResponse(
            comparison_id=comparison_id,
            asset_id=asset_id,
            exact_hash_match=exact,
            candidate_sha256=cand_sha256,
            reference_sha256=ref_sha256,
            similarity_measurements=measurements,
            assessment=assessment,
            processing_duration_seconds=round(time.time() - start_time, 3)
        )
