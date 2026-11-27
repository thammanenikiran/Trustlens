import time
import uuid
from pathlib import Path
from typing import Any, Dict, List, Optional

from app.core.config import settings
from app.providers.brave_search import BraveSearchProvider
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
from app.utils.domain_analyzer import analyze_domain_authority
from app.utils.hashing import compute_sha256_bytes, compute_sha256_file
from app.utils.pdf_parser import extract_pdf_data
from app.utils.text_matcher import calculate_text_similarity


class DocumentResearchService:
    """
    Document verification and research service.
    Extracts PDF text and metadata, protects personal identifiers (PII),
    queries non-sensitive document titles against public institutional domains,
    and conducts text similarity checks using RapidFuzz against references.
    """

    def __init__(self, search_provider: Optional[BraveSearchProvider] = None):
        self.search_provider = search_provider or BraveSearchProvider()
        self.evaluator = EvidenceEvaluator()

    async def execute_document_research(
        self,
        document_path: Path,
        title: Optional[str] = None,
        reference_doc_path: Optional[Path] = None,
        reference_text: Optional[str] = None,
        consent_to_external_search: bool = False,
        asset_id: Optional[str] = None,
        max_results: Optional[int] = None
    ) -> ResearchReport:
        """
        Executes document verification research:
        1. Computes document cryptographic hash (SHA-256).
        2. Safely extracts text, page count, and metadata via pypdf.
        3. Scans for sensitive identifiers (Aadhaar, PAN, Passport, Credit Cards).
        4. If sensitive items detected, blocks external queries unless user gave explicit consent.
        5. Conducts RapidFuzz text similarity comparison if reference provided.
        6. Queries public institution websites using approved public titles.
        """
        start_time = time.time()
        research_id = str(uuid.uuid4())
        limit = max_results or settings.MAX_SEARCH_RESULTS

        file_sha256 = compute_sha256_file(document_path)
        pdf_data = extract_pdf_data(document_path)

        similarity_measurements: List[SimilarityMeasurement] = []
        reference_matches: List[ReferenceMatch] = []
        providers_executed: List[ProviderExecutionReport] = []
        sources: List[SourceItem] = []
        search_queries: List[str] = []

        # 1. Compare against reference document if provided
        if reference_doc_path and reference_doc_path.is_file():
            ref_sha256 = compute_sha256_file(reference_doc_path)
            ref_pdf = extract_pdf_data(reference_doc_path)
            
            is_exact = (file_sha256 == ref_sha256)
            similarity_measurements.append(SimilarityMeasurement(
                metric="sha256",
                score=1.0 if is_exact else 0.0,
                description="Cryptographic SHA-256 document comparison",
                is_match=is_exact
            ))

            sim_metrics = calculate_text_similarity(pdf_data.full_text, ref_pdf.full_text)
            similarity_measurements.append(SimilarityMeasurement(
                metric="rapidfuzz_token_sort_ratio",
                score=sim_metrics["token_sort_ratio"],
                description="Document textual comparison (word order invariant)",
                is_match=sim_metrics["token_sort_ratio"] >= 0.85
            ))
            similarity_measurements.append(SimilarityMeasurement(
                metric="composite_text_similarity",
                score=sim_metrics["composite_score"],
                description="Composite text similarity score across RapidFuzz metrics",
                is_match=sim_metrics["composite_score"] >= 0.85
            ))

            reference_matches.append(ReferenceMatch(
                reference_id="supplied_reference_document",
                match_type="exact_sha256" if is_exact else "text_similarity",
                similarity_score=1.0 if is_exact else sim_metrics["composite_score"],
                details={
                    "token_sort_ratio": sim_metrics["token_sort_ratio"],
                    "levenshtein_ratio": sim_metrics["ratio"],
                    "candidate_pages": pdf_data.page_count,
                    "reference_pages": ref_pdf.page_count
                }
            ))
        elif reference_text:
            sim_metrics = calculate_text_similarity(pdf_data.full_text, reference_text)
            similarity_measurements.append(SimilarityMeasurement(
                metric="composite_text_similarity",
                score=sim_metrics["composite_score"],
                description="Comparison against supplied reference text",
                is_match=sim_metrics["composite_score"] >= 0.85
            ))
            reference_matches.append(ReferenceMatch(
                reference_id="supplied_reference_text",
                match_type="text_similarity",
                similarity_score=sim_metrics["composite_score"],
                details=sim_metrics
            ))

        # 2. Formulate search queries respecting confidentiality
        # Only use approved public title or metadata title
        doc_title = title or pdf_data.metadata.get("Title")
        
        can_search_externally = True
        if pdf_data.detected_sensitive_fields and not consent_to_external_search:
            # Sensitive fields detected; refuse to send document text or terms to external engines
            can_search_externally = False
            providers_executed.append(ProviderExecutionReport(
                name="privacy_guard",
                status=ProviderStatus.DISABLED,
                details=(
                    f"External search blocked: detected personal identifiers ({', '.join(pdf_data.detected_sensitive_fields)}). "
                    "Explicit consent required to transmit document queries externally."
                ),
                duration_ms=0.0
            ))

        if can_search_externally and doc_title and doc_title.strip():
            # Only search with the public non-sensitive title
            clean_title = doc_title.strip()[:100]
            search_queries.append(f'"{clean_title}"')
            search_queries.append(f"{clean_title} official notification")

            if self.search_provider.is_configured():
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
            else:
                providers_executed.append(ProviderExecutionReport(
                    name=self.search_provider.provider_name,
                    status=ProviderStatus.MISSING_CREDENTIALS,
                    details="BRAVE_SEARCH_API_KEY not configured. Public document source discovery bypassed.",
                    duration_ms=0.0
                ))

        # 3. Synthesize evidence
        supporting, conflicting, limitations, overall = self.evaluator.evaluate_evidence(
            research_type=ResearchType.DOCUMENT.value,
            sources=sources[:limit],
            reference_matches=reference_matches,
            similarity_measurements=similarity_measurements,
            providers_executed=providers_executed,
            detected_sensitive_fields=pdf_data.detected_sensitive_fields
        )

        duration = round(time.time() - start_time, 3)

        return ResearchReport(
            research_id=research_id,
            asset_id=asset_id,
            research_type=ResearchType.DOCUMENT,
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
            },
            research_limitations=limitations,
            overall_assessment=overall,
            processing_duration_seconds=duration
        )
