import time
import uuid
from pathlib import Path
from typing import Any, Dict, List, Optional

from app.core.config import settings
from app.providers.brave_search import BraveSearchProvider
from app.providers.google_vision import GoogleVisionProvider
from app.schemas.research import (
    ProviderExecutionReport,
    ProviderStatus,
    ReferenceMatch,
    ResearchReport,
    ResearchType,
    SimilarityMeasurement,
    SourceItem,
)
from app.services.evidence_evaluator import EvidenceEvaluator
from app.utils.hashing import compute_sha256_file
from app.utils.video_processor import extract_video_keyframes


class VideoResearchService:
    """
    Video provenance research service.
    Extracts keyframes using OpenCV, hashes keyframe timestamps,
    queries video metadata across search engines, and matches scene references.
    """

    def __init__(
        self,
        search_provider: Optional[BraveSearchProvider] = None,
        vision_provider: Optional[GoogleVisionProvider] = None
    ):
        self.search_provider = search_provider or BraveSearchProvider()
        self.vision_provider = vision_provider or GoogleVisionProvider()
        self.evaluator = EvidenceEvaluator()

    async def execute_video_research(
        self,
        video_path: Path,
        title: Optional[str] = None,
        metadata: Optional[Dict[str, Any]] = None,
        asset_id: Optional[str] = None,
        max_results: Optional[int] = None
    ) -> ResearchReport:
        """
        Executes video provenance research:
        1. Calculates whole-file cryptographic SHA-256.
        2. Extracts keyframes using OpenCV with timestamp indexing.
        3. Generates metadata and title search queries for related published video discovery.
        4. Queries Brave Search provider for published video occurrences.
        5. Evaluates timestamped keyframe evidence.
        """
        start_time = time.time()
        research_id = str(uuid.uuid4())
        limit = max_results or settings.MAX_SEARCH_RESULTS

        file_sha256 = compute_sha256_file(video_path)

        # 1. Extract keyframes using OpenCV
        keyframes = extract_video_keyframes(
            video_path=video_path,
            max_keyframes=settings.MAX_KEYFRAMES_EXTRACTED,
            similarity_threshold=settings.KEYFRAME_SIMILARITY_THRESHOLD
        )

        reference_matches: List[ReferenceMatch] = []
        similarity_measurements: List[SimilarityMeasurement] = []
        providers_executed: List[ProviderExecutionReport] = []
        sources: List[SourceItem] = []
        search_queries: List[str] = []

        # Record keyframe fingerprint matches
        for kf in keyframes:
            reference_matches.append(ReferenceMatch(
                reference_id=f"keyframe_{kf.frame_index}",
                match_type="keyframe_timestamp",
                similarity_score=1.0,
                details={
                    "frame_index": kf.frame_index,
                    "timestamp_seconds": kf.timestamp_seconds,
                    "sha256": kf.sha256,
                    "phash": kf.phash
                }
            ))

        # 2. Formulate video search queries
        if title and title.strip():
            search_queries.append(f'"{title.strip()}" video')
            search_queries.append(f"{title.strip()} broadcast")
        elif metadata and metadata.get("description"):
            desc = str(metadata["description"]).strip()[:80]
            search_queries.append(f"{desc} video")
        else:
            search_queries.append(f"video fingerprint {file_sha256[:16]}")

        # 3. Search for related published video records
        if not self.search_provider.is_configured():
            providers_executed.append(ProviderExecutionReport(
                name=self.search_provider.provider_name,
                status=ProviderStatus.MISSING_CREDENTIALS,
                details="BRAVE_SEARCH_API_KEY not configured. Published video discovery bypassed.",
                duration_ms=0.0
            ))
        else:
            seen_urls = set()
            for q in search_queries[:2]:
                q_start = time.time()
                res = await self.search_provider.search(q, max_results=limit)
                q_dur = (time.time() - q_start) * 1000

                providers_executed.append(ProviderExecutionReport(
                    name=f"brave_search[{q[:25]}...]",
                    status=res.get("status", ProviderStatus.ERROR),
                    details=res.get("error_message"),
                    duration_ms=round(q_dur, 2)
                ))

                for s in res.get("results", []):
                    if s.url not in seen_urls:
                        seen_urls.add(s.url)
                        sources.append(s)

        # 4. Synthesize evidence
        supporting, conflicting, limitations, overall = self.evaluator.evaluate_evidence(
            research_type=ResearchType.VIDEO.value,
            sources=sources[:limit],
            reference_matches=reference_matches,
            similarity_measurements=similarity_measurements,
            providers_executed=providers_executed
        )

        duration = round(time.time() - start_time, 3)

        return ResearchReport(
            research_id=research_id,
            asset_id=asset_id,
            research_type=ResearchType.VIDEO,
            search_queries=search_queries,
            providers_executed=providers_executed,
            source_urls=[s.url for s in sources[:limit]],
            sources=sources[:limit],
            reference_matches=reference_matches,
            similarity_measurements=similarity_measurements,
            supporting_evidence=supporting,
            conflicting_evidence=conflicting,
            provider_availability={
                "brave_search": self.search_provider.get_status().value,
                "google_cloud_vision": self.vision_provider.get_status().value
            },
            research_limitations=limitations,
            overall_assessment=overall,
            processing_duration_seconds=duration
        )
