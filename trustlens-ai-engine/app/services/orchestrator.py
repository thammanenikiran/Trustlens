"""Forensic Orchestration Service.
Inspects capabilities, detects file types, routes requests to appropriate analyzers.
"""
import time
import shutil
import platform
from pathlib import Path
from typing import Optional, Dict, Any, List
from fastapi import UploadFile

from app.analyzers.image_analyzer import ImageAnalyzer
from app.analyzers.video_analyzer import VideoAnalyzer
from app.analyzers.document_analyzer import DocumentAnalyzer
from app.services.report_generator import ReportGenerator
from app.schemas.forensic_report import ForensicReport
from app.schemas.common import CapabilitiesResponse, CapabilityInfo
from app.utils.file_utils import secure_temp_file
from app.core.config import settings
from app.core.exceptions import FileValidationError


class ForensicOrchestrator:
    """Coordinates forensic analyzers, system capabilities, and file routing."""

    def __init__(self):
        self.image_analyzer = ImageAnalyzer()
        self.video_analyzer = VideoAnalyzer()
        self.document_analyzer = DocumentAnalyzer()

    def get_capabilities(self) -> CapabilitiesResponse:
        """Inspect host environment and return available vs unavailable capabilities."""
        avail: List[CapabilityInfo] = [
            CapabilityInfo(
                name="file_signature_validation",
                category="image, video, document",
                available=True,
                details="Magic byte binary header inspection and MIME validation."
            ),
            CapabilityInfo(
                name="sha256_streaming_integrity",
                category="integrity",
                available=True,
                details="Chunked SHA-256 computation and provenance matching."
            ),
            CapabilityInfo(
                name="error_level_analysis",
                category="image",
                available=True,
                details="JPEG compression error level variance and visualization."
            ),
            CapabilityInfo(
                name="noise_inconsistency_analysis",
                category="image",
                available=True,
                details="High-frequency Laplacian sensor noise distribution across spatial tiles."
            ),
            CapabilityInfo(
                name="copy_move_detection",
                category="image",
                available=True,
                details="ORB keypoint matching with distance thresholds and spatial translation clustering."
            ),
            CapabilityInfo(
                name="perceptual_hashing",
                category="image, document",
                available=True,
                details="aHash, pHash, dHash, and wHash generation."
            ),
            CapabilityInfo(
                name="video_stream_forensics",
                category="video",
                available=True,
                details="OpenCV video stream decoding, FPS, frame count, and duration analysis."
            ),
            CapabilityInfo(
                name="duplicate_frame_detection",
                category="video",
                available=True,
                details="Temporal duplicate and frozen sequence detection."
            ),
            CapabilityInfo(
                name="temporal_transition_analysis",
                category="video",
                available=True,
                details="Color histogram correlation and scene cut detection."
            ),
            CapabilityInfo(
                name="pdf_structure_and_metadata",
                category="document",
                available=True,
                details="PyMuPDF parsing, metadata extraction, incremental revisions check."
            ),
            CapabilityInfo(
                name="pdf_rendering_and_embedded_images",
                category="document",
                available=True,
                details="First page 120 DPI rendering and raster embedded image extraction."
            ),
            CapabilityInfo(
                name="digital_signature_presence",
                category="document",
                available=True,
                details="Identification of /Type /Sig and /ByteRange dictionary fields."
            ),
            CapabilityInfo(
                name="pairwise_media_comparison",
                category="comparison",
                available=True,
                details="SSIM, pHash difference, and histogram correlation comparison."
            )
        ]

        unavail: List[CapabilityInfo] = []

        # Check FFmpeg
        ffmpeg_bin = shutil.which("ffmpeg")
        if not ffmpeg_bin:
            unavail.append(CapabilityInfo(
                name="ffmpeg_cli_probe",
                category="video",
                available=False,
                details="FFmpeg binary not found on host PATH. Using internal OpenCV video capture engine."
            ))

        # Check Tesseract OCR
        if not self.document_analyzer.ocr_available:
            unavail.append(CapabilityInfo(
                name="tesseract_ocr",
                category="document",
                available=False,
                details="Tesseract OCR binary not found on host PATH. Scanned image text extraction disabled."
            ))
        else:
            avail.append(CapabilityInfo(
                name="tesseract_ocr",
                category="document",
                available=True,
                details="Tesseract OCR active for optical character recognition."
            ))

        # Check optional Deepfake Model Weights
        if not self.image_analyzer.ai_model_loaded:
            unavail.append(CapabilityInfo(
                name="deepfake_ai_neural_model",
                category="image, video",
                available=False,
                details="Authentic deepfake model weights (.onnx/.pt) not present in models/ directory."
            ))
        else:
            avail.append(CapabilityInfo(
                name="deepfake_ai_neural_model",
                category="image, video",
                available=True,
                details="Deepfake neural model loaded from models/ directory."
            ))

        env_info = {
            "os": platform.system(),
            "os_release": platform.release(),
            "python_version": platform.python_version(),
            "architecture": platform.machine()
        }

        return CapabilitiesResponse(
            service_version=settings.APP_VERSION,
            available_capabilities=avail,
            unavailable_capabilities=unavail,
            system_environment=env_info
        )

    async def analyze_uploaded_file(
        self,
        file: UploadFile,
        category: str,
        asset_id: Optional[str] = None,
        reference_hash: Optional[str] = None
    ) -> ForensicReport:
        """Process an uploaded file through security validation, analysis, and report generation."""
        t_start = time.perf_counter()

        # Select size limits based on category
        if category == "image":
            max_size = settings.MAX_IMAGE_SIZE_BYTES
            allowed_cats = ["image"]
        elif category == "video":
            max_size = settings.MAX_VIDEO_SIZE_BYTES
            allowed_cats = ["video"]
        elif category == "document":
            max_size = settings.MAX_DOCUMENT_SIZE_BYTES
            allowed_cats = ["document"]
        else:
            max_size = max(settings.MAX_IMAGE_SIZE_BYTES, settings.MAX_VIDEO_SIZE_BYTES, settings.MAX_DOCUMENT_SIZE_BYTES)
            allowed_cats = ["auto"]

        with secure_temp_file(file, max_size=max_size, allowed_categories=allowed_cats) as (
            temp_path, mime_type, file_size, sha256_hash
        ):
            # Dispatch to appropriate analyzer
            if category == "image" or (category == "auto" and mime_type.startswith("image/")):
                analysis_res = self.image_analyzer.analyze(temp_path, mime_type, file.filename or "image")
            elif category == "video" or (category == "auto" and mime_type.startswith("video/")):
                analysis_res = self.video_analyzer.analyze(temp_path, mime_type, file.filename or "video")
            elif category == "document" or (category == "auto" and (mime_type == "application/pdf" or mime_type.startswith("image/"))):
                analysis_res = self.document_analyzer.analyze(temp_path, mime_type, file.filename or "document")
            else:
                raise FileValidationError(f"Could not determine suitable analyzer for detected format '{mime_type}'.")

            duration_ms = round((time.perf_counter() - t_start) * 1000, 2)

            # Generate final structured report
            report = ReportGenerator.create_report(
                analysis_result=analysis_res,
                file_name=file.filename or "unknown_file",
                sha256_hash=sha256_hash,
                file_size_bytes=file_size,
                processing_duration_ms=duration_ms,
                asset_id=asset_id,
                reference_hash=reference_hash
            )
            return report


orchestrator = ForensicOrchestrator()
