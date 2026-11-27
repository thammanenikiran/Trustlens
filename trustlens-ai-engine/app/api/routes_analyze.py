"""Forensic analysis endpoints for Image, Video, Document, and Auto-detection."""
from typing import Optional
from fastapi import APIRouter, UploadFile, File, Form, Depends
from app.schemas.forensic_report import ForensicReport
from app.services.orchestrator import orchestrator
from app.core.security import verify_internal_auth

router = APIRouter(prefix="/api/v1/analyze", tags=["Forensic Analysis"])


@router.post("/image", response_model=ForensicReport, dependencies=[Depends(verify_internal_auth)])
async def analyze_image(
    file: UploadFile = File(..., description="Image file to analyze (JPEG, PNG, WEBP, TIFF, BMP)"),
    asset_id: Optional[str] = Form(None, description="External Asset ID from Spring Boot backend"),
    reference_hash: Optional[str] = Form(None, description="Expected SHA-256 reference hash for provenance verification")
) -> ForensicReport:
    """Perform comprehensive image forensic analysis:
    EXIF metadata, ELA, noise inconsistency, copy-move detection, perceptual hashing, and provenance verification.
    """
    return await orchestrator.analyze_uploaded_file(
        file=file,
        category="image",
        asset_id=asset_id,
        reference_hash=reference_hash
    )


@router.post("/video", response_model=ForensicReport, dependencies=[Depends(verify_internal_auth)])
async def analyze_video(
    file: UploadFile = File(..., description="Video file to analyze (MP4, AVI, MKV, MOV, WEBM)"),
    asset_id: Optional[str] = Form(None, description="External Asset ID from Spring Boot backend"),
    reference_hash: Optional[str] = Form(None, description="Expected SHA-256 reference hash")
) -> ForensicReport:
    """Perform video stream forensics:
    Duration, resolution, frame rate, uniform frame sampling, duplicate/frozen frame detection,
    color histogram transition analysis, and keyframe extraction.
    """
    return await orchestrator.analyze_uploaded_file(
        file=file,
        category="video",
        asset_id=asset_id,
        reference_hash=reference_hash
    )


@router.post("/document", response_model=ForensicReport, dependencies=[Depends(verify_internal_auth)])
async def analyze_document(
    file: UploadFile = File(..., description="Document file to analyze (PDF, PNG, JPG, JPEG)"),
    asset_id: Optional[str] = Form(None, description="External Asset ID from Spring Boot backend"),
    reference_hash: Optional[str] = Form(None, description="Expected SHA-256 reference hash")
) -> ForensicReport:
    """Perform document forensic analysis:
    PDF structural audit, incremental revisions, embedded image extraction, font diversity analysis,
    digital signature dictionary detection (with PKI disclaimer), and page rendering.
    """
    return await orchestrator.analyze_uploaded_file(
        file=file,
        category="document",
        asset_id=asset_id,
        reference_hash=reference_hash
    )


@router.post("/auto", response_model=ForensicReport, dependencies=[Depends(verify_internal_auth)])
async def analyze_auto(
    file: UploadFile = File(..., description="Media file of any supported format"),
    asset_id: Optional[str] = Form(None, description="External Asset ID"),
    reference_hash: Optional[str] = Form(None, description="Expected SHA-256 reference hash")
) -> ForensicReport:
    """Automatically detect file type using binary magic bytes and dispatch to appropriate analyzer."""
    return await orchestrator.analyze_uploaded_file(
        file=file,
        category="auto",
        asset_id=asset_id,
        reference_hash=reference_hash
    )
