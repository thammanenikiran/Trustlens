"""Full Forensic Report Schema."""
from typing import Any, Dict, List, Optional
from pydantic import BaseModel, Field
from app.schemas.common import (
    FindingItem,
    EvidenceReference,
    ReferenceIntegrityResult,
    OverallAssessment
)


class ForensicReport(BaseModel):
    analysis_id: str = Field(..., description="Unique UUID for this analysis session")
    asset_id: Optional[str] = Field(None, description="External Asset ID from Spring Boot backend")
    file_name: str = Field(..., description="Original or sanitized file name")
    file_type: str = Field(..., description="Detected MIME type (validated from binary header)")
    file_size_bytes: int = Field(..., description="Exact file size in bytes")
    sha256_hash: str = Field(..., description="Computed SHA-256 cryptographic hash")
    analysis_timestamp: str = Field(..., description="ISO 8601 UTC timestamp of analysis")
    
    extracted_metadata: Dict[str, Any] = Field(
        default_factory=dict,
        description="Extracted file properties (EXIF, container tags, PDF attributes)"
    )
    
    forensic_techniques_executed: List[str] = Field(
        default_factory=list,
        description="List of forensic algorithms and techniques executed"
    )
    
    individual_findings: List[FindingItem] = Field(
        default_factory=list,
        description="Individual technique results with objective metrics"
    )
    
    evidence_references: List[EvidenceReference] = Field(
        default_factory=list,
        description="Visual and structural evidence artifacts"
    )
    
    reference_integrity_result: ReferenceIntegrityResult = Field(
        ...,
        description="Provenance and cryptographic hash verification"
    )
    
    analysis_limitations: List[str] = Field(
        default_factory=list,
        description="Technical limitations and boundary conditions"
    )
    
    unavailable_capabilities: List[str] = Field(
        default_factory=list,
        description="Techniques skipped due to missing host dependencies (e.g. OCR, FFmpeg, AI weights)"
    )
    
    processing_duration_ms: float = Field(
        ...,
        description="Elapsed processing time in milliseconds"
    )
    
    overall_assessment: OverallAssessment = Field(
        ...,
        description="Consolidated forensic verdict and narrative"
    )
