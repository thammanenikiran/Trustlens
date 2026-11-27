"""Integrity verification and pairwise comparison endpoints."""
import tempfile
import os
from pathlib import Path
from typing import Optional
from fastapi import APIRouter, UploadFile, File, Form, Depends
from app.schemas.common import (
    HashVerificationResponse,
    ImageComparisonResponse,
    DocumentComparisonResponse
)
from app.services.hash_service import HashService
from app.core.security import verify_internal_auth
from app.utils.file_utils import secure_temp_file
from app.core.config import settings

router = APIRouter(prefix="/api/v1", tags=["Integrity & Comparison"])


@router.post("/verify/hash", response_model=HashVerificationResponse, dependencies=[Depends(verify_internal_auth)])
async def verify_hash(
    file: UploadFile = File(..., description="File to compute and verify SHA-256 hash"),
    reference_hash: Optional[str] = Form(None, description="Trusted baseline reference hash")
) -> HashVerificationResponse:
    """Compute streamed SHA-256 hash and compare against optional reference hash."""
    max_size = max(settings.MAX_IMAGE_SIZE_BYTES, settings.MAX_VIDEO_SIZE_BYTES, settings.MAX_DOCUMENT_SIZE_BYTES)
    with secure_temp_file(file, max_size=max_size, allowed_categories=["auto"]) as (
        temp_path, mime_type, file_size, sha256_hash
    ):
        return HashService.verify_hash(temp_path, reference_hash)


@router.post("/compare/images", response_model=ImageComparisonResponse, dependencies=[Depends(verify_internal_auth)])
async def compare_images(
    file1: UploadFile = File(..., description="First image"),
    file2: UploadFile = File(..., description="Second image to compare against")
) -> ImageComparisonResponse:
    """Compare two images for structural similarity (SSIM), perceptual hash difference, and histogram correlation."""
    with secure_temp_file(file1, max_size=settings.MAX_IMAGE_SIZE_BYTES, allowed_categories=["image"]) as (
        path1, _, _, _
    ):
        with secure_temp_file(file2, max_size=settings.MAX_IMAGE_SIZE_BYTES, allowed_categories=["image"]) as (
            path2, _, _, _
        ):
            return HashService.compare_images(path1, path2)


@router.post("/compare/documents", response_model=DocumentComparisonResponse, dependencies=[Depends(verify_internal_auth)])
async def compare_documents(
    doc1: UploadFile = File(..., description="First document (PDF)"),
    doc2: UploadFile = File(..., description="Second document (PDF)")
) -> DocumentComparisonResponse:
    """Compare two PDF documents across page structure, metadata, and extracted text."""
    with secure_temp_file(doc1, max_size=settings.MAX_DOCUMENT_SIZE_BYTES, allowed_categories=["document"]) as (
        path1, _, _, _
    ):
        with secure_temp_file(doc2, max_size=settings.MAX_DOCUMENT_SIZE_BYTES, allowed_categories=["document"]) as (
            path2, _, _, _
        ):
            return HashService.compare_documents(path1, path2)
