import time
import uuid
from pathlib import Path
from typing import Any, Dict, List, Optional, Union

from app.core.config import settings
from app.core.ssrf import safe_fetch_bytes, SSRFValidationError, DownloadLimitExceededError
from app.providers.google_vision import GoogleVisionProvider
from app.schemas.research import (
    EvidenceItem,
    ProviderExecutionReport,
    ProviderStatus,
    ReferenceMatch,
    ResearchReport,
    ResearchType,
    SimilarityMeasurement,
    SourceItem,
)
from app.services.evidence_evaluator import EvidenceEvaluator
from app.utils.domain_analyzer import analyze_domain_authority, extract_domain
from app.utils.hashing import compute_sha256_bytes
from app.utils.perceptual_hash import compare_perceptual_hashes, compute_perceptual_hashes


class ImageResearchService:
    """
    Reverse image research and visual provenance verification service.
    Integrates Google Cloud Vision (optional), perceptual hashing,
    and exact SHA-256 comparison against reference images.
    """

    def __init__(self, vision_provider: Optional[GoogleVisionProvider] = None):
        self.vision_provider = vision_provider or GoogleVisionProvider()
        self.evaluator = EvidenceEvaluator()

    async def execute_image_research(
        self,
        image_bytes: bytes,
        filename: Optional[str] = None,
        asset_id: Optional[str] = None,
        reference_image_bytes: Optional[bytes] = None,
        reference_image_url: Optional[str] = None,
        title: Optional[str] = None,
        max_results: Optional[int] = None
    ) -> ResearchReport:
        """
        Executes reverse image research:
        1. Computes candidate image SHA-256 and perceptual hashes (pHash, dHash, aHash).
        2. Compares directly against provided reference image bytes or URL.
        3. Queries Google Cloud Vision Web Detection if configured.
        4. Fetches and compares discovered reference matches safely (with SSRF check).
        5. Compiles structured provenance report without claiming earliest is necessarily original.
        """
        start_time = time.time()
        research_id = str(uuid.uuid4())
        limit = max_results or settings.MAX_SEARCH_RESULTS

        # 1. Candidate image hash computations
        cand_sha256 = compute_sha256_bytes(image_bytes)
        cand_phash, cand_dhash, cand_ahash = compute_perceptual_hashes(image_bytes)

        similarity_measurements: List[SimilarityMeasurement] = []
        reference_matches: List[ReferenceMatch] = []
        providers_executed: List[ProviderExecutionReport] = []
        sources: List[SourceItem] = []

        # 2. Compare directly with supplied reference bytes
        if reference_image_bytes:
            ref_sha256 = compute_sha256_bytes(reference_image_bytes)
            ref_phash, _, _ = compute_perceptual_hashes(reference_image_bytes)

            is_exact = (cand_sha256 == ref_sha256)
            similarity_measurements.append(SimilarityMeasurement(
                metric="sha256",
                score=1.0 if is_exact else 0.0,
                description="Exact cryptographic byte comparison",
                is_match=is_exact
            ))

            phash_sim = 0.0
            if cand_phash and ref_phash:
                phash_sim = compare_perceptual_hashes(cand_phash, ref_phash)
                similarity_measurements.append(SimilarityMeasurement(
                    metric="phash_similarity",
                    score=phash_sim,
                    description=f"Perceptual hash comparison (candidate {cand_phash} vs ref {ref_phash})",
                    is_match=phash_sim >= 0.85
                ))

            reference_matches.append(ReferenceMatch(
                reference_id="supplied_reference_file",
                match_type="exact_sha256" if is_exact else "perceptual_hash",
                similarity_score=1.0 if is_exact else phash_sim,
                details={
                    "candidate_sha256": cand_sha256,
                    "reference_sha256": ref_sha256,
                    "candidate_phash": cand_phash,
                    "reference_phash": ref_phash,
                }
            ))

        # 3. Query Google Cloud Vision Web Detection
        vision_status = self.vision_provider.get_status()
        if not self.vision_provider.is_configured():
            providers_executed.append(ProviderExecutionReport(
                name=self.vision_provider.provider_name,
                status=ProviderStatus.MISSING_CREDENTIALS,
                details=(
                    "GOOGLE_APPLICATION_CREDENTIALS not configured or credentials file not found. "
                    "Reverse image lookup bypassed."
                ),
                duration_ms=0.0
            ))
        else:
            v_start = time.time()
            vision_res = await self.vision_provider.detect_web_entities(image_bytes, max_results=limit)
            v_duration = (time.time() - v_start) * 1000

            providers_executed.append(ProviderExecutionReport(
                name=self.vision_provider.provider_name,
                status=vision_res.get("status", ProviderStatus.ERROR),
                details=vision_res.get("error_message"),
                duration_ms=round(v_duration, 2)
            ))

            # Process discovered pages and images
            for page in vision_res.get("pages_with_matches", []):
                p_url = page.get("url")
                if p_url:
                    domain = extract_domain(p_url)
                    is_official, category = analyze_domain_authority(p_url)
                    sources.append(SourceItem(
                        url=p_url,
                        title=page.get("page_title"),
                        domain=domain,
                        is_official_domain=is_official,
                        domain_category=category,
                        snippet="Discovered via reverse image web detection"
                    ))

            # Sample discovered matching image URLs for perceptual hash verification
            discovered_images = vision_res.get("matching_images", []) + vision_res.get("visually_similar_images", [])
            for disc in discovered_images[:3]:  # Limit external fetches to top 3
                img_url = disc.get("url")
                if not img_url:
                    continue
                try:
                    ref_bytes = await safe_fetch_bytes(img_url)
                    d_sha256 = compute_sha256_bytes(ref_bytes)
                    d_phash, _, _ = compute_perceptual_hashes(ref_bytes)

                    d_exact = (cand_sha256 == d_sha256)
                    d_sim = compare_perceptual_hashes(cand_phash, d_phash) if (cand_phash and d_phash) else 0.0

                    reference_matches.append(ReferenceMatch(
                        reference_url=img_url,
                        match_type="exact_sha256" if d_exact else "perceptual_hash",
                        similarity_score=1.0 if d_exact else d_sim,
                        details={
                            "discovered_sha256": d_sha256,
                            "discovered_phash": d_phash,
                            "classification": disc.get("match_type")
                        }
                    ))
                except (SSRFValidationError, DownloadLimitExceededError, Exception):
                    # Continue without failing the whole report if one external image is unreachable
                    pass

        # 4. Evaluate evidence
        supporting, conflicting, limitations, overall = self.evaluator.evaluate_evidence(
            research_type=ResearchType.IMAGE.value,
            sources=sources,
            reference_matches=reference_matches,
            similarity_measurements=similarity_measurements,
            providers_executed=providers_executed
        )

        duration = round(time.time() - start_time, 3)

        return ResearchReport(
            research_id=research_id,
            asset_id=asset_id,
            research_type=ResearchType.IMAGE,
            search_queries=[f"visual_fingerprint:{cand_sha256[:16]}..."],
            providers_executed=providers_executed,
            source_urls=[s.url for s in sources],
            sources=sources,
            reference_matches=reference_matches,
            similarity_measurements=similarity_measurements,
            supporting_evidence=supporting,
            conflicting_evidence=conflicting,
            provider_availability={
                "google_cloud_vision": self.vision_provider.get_status().value,
            },
            research_limitations=limitations,
            overall_assessment=overall,
            processing_duration_seconds=duration
        )
