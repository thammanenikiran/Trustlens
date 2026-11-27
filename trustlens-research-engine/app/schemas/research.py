from datetime import datetime, timezone
from enum import Enum
from typing import Any, Dict, List, Optional
from pydantic import BaseModel, Field


class ResearchType(str, Enum):
    TEXT = "text"
    IMAGE = "image"
    VIDEO = "video"
    DOCUMENT = "document"
    AUTO = "auto"
    COMPARE_REFERENCE = "compare_reference"


class ProviderStatus(str, Enum):
    CONFIGURED = "configured"
    AVAILABLE = "available"
    MISSING_CREDENTIALS = "missing_credentials"
    ERROR = "error"
    DISABLED = "disabled"


class ProviderExecutionReport(BaseModel):
    name: str
    status: ProviderStatus
    details: Optional[str] = None
    duration_ms: Optional[float] = None


class SourceItem(BaseModel):
    url: str
    title: Optional[str] = None
    publication_date: Optional[str] = None
    retrieval_timestamp: str = Field(default_factory=lambda: datetime.now(timezone.utc).isoformat())
    domain: str
    is_official_domain: bool = False
    domain_category: Optional[str] = None
    snippet: Optional[str] = None
    relevance_score: Optional[float] = None


class ReferenceMatch(BaseModel):
    reference_id: Optional[str] = None
    reference_url: Optional[str] = None
    match_type: str  # exact_sha256, perceptual_hash, text_similarity, visual_match, metadata_match
    similarity_score: float = Field(ge=0.0, le=1.0)
    details: Dict[str, Any] = Field(default_factory=dict)


class SimilarityMeasurement(BaseModel):
    metric: str  # sha256, phash_similarity, rapidfuzz_ratio, token_sort_ratio, etc.
    score: float = Field(ge=0.0, le=1.0)
    description: str
    is_match: bool


class EvidenceItem(BaseModel):
    claim_or_observation: str
    source_url: Optional[str] = None
    supporting: bool  # True if supports candidate, False if contradicts/conflicts
    reasoning: str
    confidence_assessment: str  # e.g. "verified_official", "corroborated_public_news", "unverified_third_party"


class OverallAssessment(BaseModel):
    status: str  # corroborated, disputed, insufficient_evidence, inconclusive, unverified
    summary: str
    limitations: List[str] = Field(default_factory=list)
    recommendations: List[str] = Field(default_factory=list)


class ResearchReport(BaseModel):
    research_id: str
    asset_id: Optional[str] = None
    research_type: ResearchType
    search_queries: List[str] = Field(default_factory=list)
    providers_executed: List[ProviderExecutionReport] = Field(default_factory=list)
    source_urls: List[str] = Field(default_factory=list)
    sources: List[SourceItem] = Field(default_factory=list)
    reference_matches: List[ReferenceMatch] = Field(default_factory=list)
    similarity_measurements: List[SimilarityMeasurement] = Field(default_factory=list)
    supporting_evidence: List[EvidenceItem] = Field(default_factory=list)
    conflicting_evidence: List[EvidenceItem] = Field(default_factory=list)
    provider_availability: Dict[str, str] = Field(default_factory=dict)
    research_limitations: List[str] = Field(default_factory=list)
    overall_assessment: OverallAssessment
    processing_duration_seconds: float
    created_at: str = Field(default_factory=lambda: datetime.now(timezone.utc).isoformat())


# Request Models
class TextResearchRequest(BaseModel):
    text: str = Field(..., min_length=1, description="Text snippet, article excerpt or claim to research")
    title: Optional[str] = Field(None, description="Optional document or claim title")
    metadata: Optional[Dict[str, Any]] = Field(default=None, description="Optional metadata (authors, dates, source tags)")
    asset_id: Optional[str] = Field(None, description="Optional asset ID from TrustLens Spring Boot system")
    max_results: Optional[int] = Field(None, ge=1, le=50, description="Override maximum search results limit")


class ReferenceCompareRequest(BaseModel):
    asset_id: Optional[str] = None
    candidate_text: Optional[str] = None
    reference_text: Optional[str] = None


class ReferenceCompareResponse(BaseModel):
    comparison_id: str
    asset_id: Optional[str] = None
    exact_hash_match: bool
    candidate_sha256: str
    reference_sha256: Optional[str] = None
    similarity_measurements: List[SimilarityMeasurement] = Field(default_factory=list)
    assessment: str
    processing_duration_seconds: float


class CapabilitiesResponse(BaseModel):
    service: str = "trustlens-research-engine"
    version: str = "1.0.0"
    providers: Dict[str, Dict[str, Any]]
    supported_media_types: Dict[str, List[str]]
    limits: Dict[str, Any]
    security_features: List[str]
