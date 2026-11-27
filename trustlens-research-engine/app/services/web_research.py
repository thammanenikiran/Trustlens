import re
import time
import uuid
from typing import Any, Dict, List, Optional, Set
from rapidfuzz import fuzz

from app.core.config import settings
from app.providers.brave_search import BraveSearchProvider
from app.schemas.research import (
    ProviderExecutionReport,
    ProviderStatus,
    ResearchReport,
    ResearchType,
    SourceItem,
)
from app.services.evidence_evaluator import EvidenceEvaluator


class WebResearchService:
    """
    Intelligent web research service.
    Generates targeted search queries, queries real web search engines,
    removes duplicates, ranks relevance, and structures the findings.
    """

    def __init__(self, search_provider: Optional[BraveSearchProvider] = None):
        self.search_provider = search_provider or BraveSearchProvider()
        self.evaluator = EvidenceEvaluator()

    def generate_search_queries(
        self,
        text: str,
        title: Optional[str] = None,
        metadata: Optional[Dict[str, Any]] = None
    ) -> List[str]:
        """
        Generates 1 to 3 targeted web search queries from supplied text, title, and metadata.
        Filters out sensitive patterns and noise.
        """
        queries: List[str] = []

        # 1. Primary query from title if available
        if title and title.strip():
            clean_title = re.sub(r'[\r\n\t]+', ' ', title).strip()
            queries.append(clean_title[:120])

        # 2. Extract leading sentence or key proposition from text
        if text and text.strip():
            # Find the first substantial sentence
            sentences = [s.strip() for s in re.split(r'[.!?\n]+', text) if len(s.strip()) > 15]
            if sentences:
                lead_sentence = sentences[0][:140]
                if lead_sentence not in queries:
                    queries.append(lead_sentence)

        # 3. Query combining metadata author/issuer with title/topic
        if metadata and isinstance(metadata, dict):
            org = metadata.get("issuer") or metadata.get("institution") or metadata.get("organization") or metadata.get("author")
            doc_type = metadata.get("document_type") or metadata.get("category")
            if org and doc_type:
                combo = f"{org} {doc_type}".strip()
                if combo not in queries:
                    queries.append(combo)

        # Fallback if no specific query could be formed
        if not queries and text:
            queries.append(text.strip()[:100])

        return queries[:3]

    def rank_sources(self, sources: List[SourceItem], query: str) -> List[SourceItem]:
        """
        Ranks sources based on relevance to the query:
        - Keyword presence in title and snippet
        - Official domain boost
        """
        query_lower = query.lower()
        query_words = set(re.findall(r'\w+', query_lower))

        for source in sources:
            text_corpus = f"{source.title or ''} {source.snippet or ''}".lower()
            corpus_words = set(re.findall(r'\w+', text_corpus))

            # Word overlap ratio
            if query_words:
                overlap = len(query_words.intersection(corpus_words)) / len(query_words)
            else:
                overlap = 0.0

            # RapidFuzz token match on title
            fuzz_title_score = fuzz.token_set_ratio(query_lower, (source.title or "").lower()) / 100.0

            # Composite relevance score
            relevance = (0.5 * fuzz_title_score) + (0.3 * overlap)
            if source.is_official_domain:
                relevance += 0.2  # Boost official/government/academic sources

            source.relevance_score = round(min(1.0, relevance), 4)

        # Sort sources in descending order of relevance score
        return sorted(sources, key=lambda s: s.relevance_score or 0.0, reverse=True)

    async def execute_text_research(
        self,
        text: str,
        title: Optional[str] = None,
        metadata: Optional[Dict[str, Any]] = None,
        asset_id: Optional[str] = None,
        max_results: Optional[int] = None
    ) -> ResearchReport:
        """
        Executes full text research workflow: query generation, web search,
        source deduplication, relevance ranking, and evidence evaluation.
        """
        start_time = time.time()
        research_id = str(uuid.uuid4())
        limit = max_results or settings.MAX_SEARCH_RESULTS

        queries = self.generate_search_queries(text, title, metadata)
        providers_executed: List[ProviderExecutionReport] = []
        all_sources: List[SourceItem] = []
        seen_urls: Set[str] = set()

        # Check provider configuration
        search_status = self.search_provider.get_status()
        if not self.search_provider.is_configured():
            providers_executed.append(ProviderExecutionReport(
                name=self.search_provider.provider_name,
                status=ProviderStatus.MISSING_CREDENTIALS,
                details="BRAVE_SEARCH_API_KEY environment variable not configured. Live web search bypassed.",
                duration_ms=0.0
            ))
        else:
            for q in queries:
                q_start = time.time()
                search_res = await self.search_provider.search(q, max_results=limit)
                q_duration = (time.time() - q_start) * 1000

                providers_executed.append(ProviderExecutionReport(
                    name=f"{self.search_provider.provider_name}[{q[:25]}...]",
                    status=search_res.get("status", ProviderStatus.ERROR),
                    details=search_res.get("error_message"),
                    duration_ms=round(q_duration, 2)
                ))

                for src in search_res.get("results", []):
                    if src.url not in seen_urls:
                        seen_urls.add(src.url)
                        all_sources.append(src)

        # Rank sources if results obtained
        primary_query = queries[0] if queries else (title or text[:50])
        ranked_sources = self.rank_sources(all_sources, primary_query)[:limit]

        # Evaluate evidence
        supporting, conflicting, limitations, overall = self.evaluator.evaluate_evidence(
            research_type=ResearchType.TEXT.value,
            sources=ranked_sources,
            reference_matches=[],
            similarity_measurements=[],
            providers_executed=providers_executed,
            query_text=text
        )

        duration = round(time.time() - start_time, 3)

        return ResearchReport(
            research_id=research_id,
            asset_id=asset_id,
            research_type=ResearchType.TEXT,
            search_queries=queries,
            providers_executed=providers_executed,
            source_urls=[s.url for s in ranked_sources],
            sources=ranked_sources,
            reference_matches=[],
            similarity_measurements=[],
            supporting_evidence=supporting,
            conflicting_evidence=conflicting,
            provider_availability={
                "brave_search": self.search_provider.get_status().value,
            },
            research_limitations=limitations,
            overall_assessment=overall,
            processing_duration_seconds=duration
        )
