"""Abstract base class for all modal forensic analyzers."""
from abc import ABC, abstractmethod
from pathlib import Path
from typing import Dict, Any, List, Optional
from app.schemas.common import FindingItem, EvidenceReference


class AnalysisResult:
    """Internal container for raw analyzer outputs before final report assembly."""
    def __init__(
        self,
        file_type: str,
        extracted_metadata: Dict[str, Any],
        techniques_executed: List[str],
        findings: List[FindingItem],
        evidence_references: List[EvidenceReference],
        limitations: List[str],
        unavailable_capabilities: List[str]
    ):
        self.file_type = file_type
        self.extracted_metadata = extracted_metadata
        self.techniques_executed = techniques_executed
        self.findings = findings
        self.evidence_references = evidence_references
        self.limitations = limitations
        self.unavailable_capabilities = unavailable_capabilities


class BaseAnalyzer(ABC):
    """Base analyzer interface."""

    @abstractmethod
    def analyze(self, file_path: Path, mime_type: str, file_name: str) -> AnalysisResult:
        """Run multimodal forensic analysis on the given local file."""
        pass
