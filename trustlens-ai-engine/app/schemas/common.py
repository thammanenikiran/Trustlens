"""Common data structures, enums, and response schemas."""
from enum import Enum
from typing import Any, Dict, List, Optional
from pydantic import BaseModel, Field


class FindingStatus(str, Enum):
    NORMAL = "NORMAL"
    SUSPICIOUS = "SUSPICIOUS"
    ANOMALOUS = "ANOMALOUS"
    INCONCLUSIVE = "INCONCLUSIVE"
    NOT_APPLICABLE = "NOT_APPLICABLE"


class VerdictType(str, Enum):
    AUTHENTIC_MATCH = "AUTHENTIC_MATCH"
    NO_TAMPERING_DETECTED_HEURISTIC = "NO_TAMPERING_DETECTED_HEURISTIC"
    SUSPICIOUS_ANOMALIES_DETECTED = "SUSPICIOUS_ANOMALIES_DETECTED"
    TAMPERING_INDICATORS_DETECTED = "TAMPERING_INDICATORS_DETECTED"
    INCONCLUSIVE = "INCONCLUSIVE"


class ProvenanceStatus(str, Enum):
    VERIFIED_EXACT_MATCH = "VERIFIED_EXACT_MATCH"
    HASH_MISMATCH = "HASH_MISMATCH"
    UNVERIFIED_NO_REFERENCE = "UNVERIFIED_NO_REFERENCE"


class FindingItem(BaseModel):
    technique: str = Field(..., description="Forensic technique name")
    status: FindingStatus = Field(..., description="Evaluation status of this specific technique")
    details: str = Field(..., description="Factual and objective details of the forensic finding")
    confidence_metric: Optional[Any] = Field(None, description="Objective measured metric (never a fabricated or random score)")


class EvidenceReference(BaseModel):
    type: str = Field(..., description="Type of evidence: ELA_MASK, NOISE_MAP, KEYPOINT_MATCH, KEYFRAME, etc.")
    description: str = Field(..., description="Context of the evidence")
    data: Optional[str] = Field(None, description="Base64 encoded image or structured serialized evidence")
    timestamp: Optional[str] = Field(None, description="Timestamp for video keyframes or audio markers")
    page_number: Optional[int] = Field(None, description="Page number for multi-page documents")


class ReferenceIntegrityResult(BaseModel):
    reference_hash_provided: Optional[str] = Field(None, description="Reference hash supplied by client or ledger")
    computed_hash: str = Field(..., description="Computed SHA-256 hash of the uploaded payload")
    matches_reference: Optional[bool] = Field(None, description="True if computed hash exactly matches reference hash")
    provenance_status: ProvenanceStatus = Field(..., description="Provenance verification status")
    provenance_note: str = Field(
        ...,
        description="Factual disclaimer explaining that reference match verifies integrity, but absence does not prove manipulation."
    )


class OverallAssessment(BaseModel):
    verdict: VerdictType = Field(..., description="High-level forensic verdict based on concrete evidence")
    summary: str = Field(..., description="Detailed narrative explaining the findings")
    caveats: List[str] = Field(default_factory=list, description="Forensic disclaimers, heuristic boundaries, and legal context")


class HealthResponse(BaseModel):
    status: str
    app_name: str
    version: str
    timestamp: str
    uptime_seconds: float
    environment: str


class CapabilityInfo(BaseModel):
    name: str
    category: str
    available: bool
    details: str


class CapabilitiesResponse(BaseModel):
    service_version: str
    available_capabilities: List[CapabilityInfo]
    unavailable_capabilities: List[CapabilityInfo]
    system_environment: Dict[str, Any]


class HashVerificationResponse(BaseModel):
    computed_sha256: str
    file_size_bytes: int
    detected_mime_type: str
    reference_hash: Optional[str] = None
    is_match: Optional[bool] = None
    provenance_status: ProvenanceStatus
    message: str


class ImageComparisonResponse(BaseModel):
    file1_sha256: str
    file2_sha256: str
    exact_hash_match: bool
    dimensions_match: bool
    file1_dimensions: List[int]
    file2_dimensions: List[int]
    structural_similarity_ssim: float
    perceptual_hash_difference: int
    histogram_correlation: float
    visual_similarity_assessment: str
    processing_duration_ms: float


class DocumentComparisonResponse(BaseModel):
    doc1_sha256: str
    doc2_sha256: str
    exact_hash_match: bool
    doc1_page_count: int
    doc2_page_count: int
    text_exact_match: bool
    text_similarity_ratio: float
    jaccard_token_similarity: float
    structural_differences: List[str]
    processing_duration_ms: float
