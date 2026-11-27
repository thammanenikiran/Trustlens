"""Forensic Report Generation Service.
Aggregates analyzer results, computes overall assessment, and attaches objective caveats.
"""
import uuid
from datetime import datetime, timezone
from typing import Optional, List
from app.analyzers.base import AnalysisResult
from app.schemas.common import (
    FindingStatus,
    VerdictType,
    ProvenanceStatus,
    OverallAssessment
)
from app.schemas.forensic_report import ForensicReport
from app.services.hash_service import HashService


class ReportGenerator:
    """Generates standardized, rigorous forensic reports."""

    STANDARD_CAVEATS: List[str] = [
        "Forensic heuristic signals (ELA, noise inconsistency, and keypoint clustering) represent probabilistic image processing indicators and must not be interpreted as absolute legal proof of manipulation.",
        "Cryptographic SHA-256 hash verification confirms bit-level byte consistency against a known baseline; it does not attest to the real-world truthfulness of the underlying content.",
        "Absence of provenance records does not classify content as fraudulent; content without baseline hashes is marked 'UNVERIFIED_NO_REFERENCE'.",
        "Digital signature presence in PDF structures indicates embedded signing dictionaries; full cryptographic certificate chain validation requires an authoritative PKI root store."
    ]

    @classmethod
    def create_report(
        cls,
        analysis_result: AnalysisResult,
        file_name: str,
        sha256_hash: str,
        file_size_bytes: int,
        processing_duration_ms: float,
        asset_id: Optional[str] = None,
        reference_hash: Optional[str] = None
    ) -> ForensicReport:
        analysis_id = str(uuid.uuid4())
        timestamp = datetime.now(timezone.utc).isoformat()

        # Build reference integrity evaluation
        ref_integrity = HashService.build_reference_integrity_result(
            computed_hash=sha256_hash,
            reference_hash=reference_hash
        )

        # Count finding statuses
        status_counts = {
            FindingStatus.NORMAL: 0,
            FindingStatus.SUSPICIOUS: 0,
            FindingStatus.ANOMALOUS: 0,
            FindingStatus.INCONCLUSIVE: 0,
            FindingStatus.NOT_APPLICABLE: 0
        }
        for f in analysis_result.findings:
            status_counts[f.status] = status_counts.get(f.status, 0) + 1

        anomalous_count = status_counts[FindingStatus.ANOMALOUS]
        suspicious_count = status_counts[FindingStatus.SUSPICIOUS]

        # Synthesize overall forensic verdict and narrative
        if anomalous_count > 0:
            verdict = VerdictType.TAMPERING_INDICATORS_DETECTED
            flagged = [f.technique for f in analysis_result.findings if f.status == FindingStatus.ANOMALOUS]
            summary = (
                f"Definitive structural or format anomaly detected in: {', '.join(flagged)}. "
                "File exhibits corruption, invalid magic headers, or critical format violations."
            )
        elif ref_integrity.provenance_status == ProvenanceStatus.VERIFIED_EXACT_MATCH:
            verdict = VerdictType.AUTHENTIC_MATCH
            if suspicious_count > 0:
                flagged = [f.technique for f in analysis_result.findings if f.status == FindingStatus.SUSPICIOUS]
                summary = (
                    f"File exactly matches trusted reference hash bit-for-bit. "
                    f"Heuristic variation noted ({', '.join(flagged)}), consistent with known re-saving or high-contrast graphics."
                )
            else:
                summary = (
                    "File matches trusted reference hash bit-for-bit. "
                    "All executed multimodal forensic checks confirmed structural, noise, and compression consistency."
                )
        elif suspicious_count >= 2:
            verdict = VerdictType.TAMPERING_INDICATORS_DETECTED
            flagged = [f.technique for f in analysis_result.findings if f.status == FindingStatus.SUSPICIOUS]
            summary = (
                f"Multiple forensic anomalies identified across: {', '.join(flagged)}. "
                "Discontinuities in compression, noise distribution, or layout indicate potential alteration."
            )
        elif suspicious_count == 1:
            verdict = VerdictType.SUSPICIOUS_ANOMALIES_DETECTED
            flagged = [f.technique for f in analysis_result.findings if f.status == FindingStatus.SUSPICIOUS]
            summary = (
                f"Single suspicious indicator detected ({flagged[0]}). "
                "Other forensic checks showed normal characteristics. Further cross-verification recommended."
            )
        elif status_counts[FindingStatus.NORMAL] > 0 and anomalous_count == 0:
            verdict = VerdictType.NO_TAMPERING_DETECTED_HEURISTIC
            summary = (
                "All executed forensic techniques yielded normal, consistent results. "
                "No heuristic manipulation indicators detected. Provenance remains unverified as no baseline hash was supplied."
            )
        else:
            verdict = VerdictType.INCONCLUSIVE
            summary = "Insufficient forensic signals or decoding limitations prevented definitive evaluation."

        assessment = OverallAssessment(
            verdict=verdict,
            summary=summary,
            caveats=list(cls.STANDARD_CAVEATS)
        )

        return ForensicReport(
            analysis_id=analysis_id,
            asset_id=asset_id,
            file_name=file_name,
            file_type=analysis_result.file_type,
            file_size_bytes=file_size_bytes,
            sha256_hash=sha256_hash,
            analysis_timestamp=timestamp,
            extracted_metadata=analysis_result.extracted_metadata,
            forensic_techniques_executed=analysis_result.techniques_executed,
            individual_findings=analysis_result.findings,
            evidence_references=analysis_result.evidence_references,
            reference_integrity_result=ref_integrity,
            analysis_limitations=analysis_result.limitations,
            unavailable_capabilities=analysis_result.unavailable_capabilities,
            processing_duration_ms=processing_duration_ms,
            overall_assessment=assessment
        )
