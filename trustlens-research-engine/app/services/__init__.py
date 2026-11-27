"""Services module for multimodal research and analysis."""
from app.services.evidence_evaluator import EvidenceEvaluator
from app.services.web_research import WebResearchService
from app.services.image_research import ImageResearchService
from app.services.video_research import VideoResearchService
from app.services.document_research import DocumentResearchService
from app.services.research_coordinator import ResearchCoordinator

__all__ = [
    "EvidenceEvaluator",
    "WebResearchService",
    "ImageResearchService",
    "VideoResearchService",
    "DocumentResearchService",
    "ResearchCoordinator",
]
