import json
from pathlib import Path
from typing import Any, Dict, List, Optional, Union
from fastapi import APIRouter, Depends, File, Form, HTTPException, Request, UploadFile, status

from app.api.dependencies import get_research_coordinator
from app.core.config import settings
from app.core.security import (
    ALLOWED_DOC_EXTENSIONS,
    ALLOWED_IMAGE_EXTENSIONS,
    ALLOWED_VIDEO_EXTENSIONS,
    save_upload_to_temp_file,
    verify_internal_service_token,
)
from app.schemas.research import (
    CapabilitiesResponse,
    ReferenceCompareRequest,
    ReferenceCompareResponse,
    ResearchReport,
    TextResearchRequest,
)
from app.services.research_coordinator import ResearchCoordinator

router = APIRouter()


@router.get("/health", tags=["System"])
async def health_check(coordinator: ResearchCoordinator = Depends(get_research_coordinator)):
    """Health check endpoint for container and Spring Boot monitoring."""
    return {
        "status": "ok",
        "service": "trustlens-research-engine",
        "version": "1.0.0",
        "port": settings.RESEARCH_PORT,
        "providers": {
            "brave_search": coordinator.web_service.search_provider.get_status().value,
            "google_cloud_vision": coordinator.image_service.vision_provider.get_status().value,
        }
    }


@router.get("/api/v1/capabilities", response_model=CapabilitiesResponse, tags=["Capabilities"])
async def get_capabilities(
    coordinator: ResearchCoordinator = Depends(get_research_coordinator),
    _: bool = Depends(verify_internal_service_token)
):
    """Returns capabilities, provider availability, and operational limits."""
    return CapabilitiesResponse(
        service="trustlens-research-engine",
        version="1.0.0",
        providers={
            "brave_search": {
                "name": "Brave Search API",
                "configured": coordinator.web_service.search_provider.is_configured(),
                "status": coordinator.web_service.search_provider.get_status().value,
                "type": "web_search"
            },
            "google_cloud_vision": {
                "name": "Google Cloud Vision Web Detection",
                "configured": coordinator.image_service.vision_provider.is_configured(),
                "status": coordinator.image_service.vision_provider.get_status().value,
                "type": "reverse_image_search"
            }
        },
        supported_media_types={
            "text": ["plain_text", "article_claims", "metadata_queries"],
            "image": sorted(list(ALLOWED_IMAGE_EXTENSIONS)),
            "video": sorted(list(ALLOWED_VIDEO_EXTENSIONS)),
            "document": sorted(list(ALLOWED_DOC_EXTENSIONS))
        },
        limits={
            "max_search_results": settings.MAX_SEARCH_RESULTS,
            "request_timeout_seconds": settings.REQUEST_TIMEOUT,
            "max_download_size_bytes": settings.MAX_DOWNLOAD_SIZE_BYTES,
            "max_upload_size_bytes": settings.MAX_UPLOAD_SIZE_BYTES,
            "max_keyframes_extracted": settings.MAX_KEYFRAMES_EXTRACTED
        },
        security_features=[
            "SSRF Protection with strict IP and redirect validation",
            "Safe Stream Fetch with Byte Quotas",
            "Configurable Internal Service Authentication",
            "Localhost Microservice Binding by Default",
            "Confidential PII Scanning and Search Suppression",
            "Zero Fabricated Search Results / Zero Mock References Policy"
        ]
    )


@router.post("/api/v1/research/text", response_model=ResearchReport, tags=["Research"])
async def research_text(
    payload: TextResearchRequest,
    coordinator: ResearchCoordinator = Depends(get_research_coordinator),
    _: bool = Depends(verify_internal_service_token)
):
    """
    Module 1: Intelligent Web Research on textual claims, metadata, and articles.
    Returns real search results via Brave Search, or explicit provider-unavailable status.
    """
    return await coordinator.web_service.execute_text_research(
        text=payload.text,
        title=payload.title,
        metadata=payload.metadata,
        asset_id=payload.asset_id,
        max_results=payload.max_results
    )


@router.post("/api/v1/research/image", response_model=ResearchReport, tags=["Research"])
async def research_image(
    file: UploadFile = File(..., description="Candidate image file"),
    asset_id: Optional[str] = Form(None),
    title: Optional[str] = Form(None),
    reference_file: Optional[UploadFile] = File(None, description="Optional authentic reference image"),
    reference_url: Optional[str] = Form(None, description="Optional public reference image URL"),
    max_results: Optional[int] = Form(None),
    coordinator: ResearchCoordinator = Depends(get_research_coordinator),
    _: bool = Depends(verify_internal_service_token)
):
    """
    Module 2: Reverse Image Research.
    Computes cryptographic SHA-256 and perceptual hashes (pHash).
    Queries Google Cloud Vision Web Detection if configured, compares reference images.
    """
    cand_path = await save_upload_to_temp_file(file, ALLOWED_IMAGE_EXTENSIONS)
    ref_path = None
    try:
        cand_bytes = cand_path.read_bytes()
        ref_bytes = None
        if reference_file and reference_file.filename:
            ref_path = await save_upload_to_temp_file(reference_file, ALLOWED_IMAGE_EXTENSIONS)
            ref_bytes = ref_path.read_bytes()

        return await coordinator.image_service.execute_image_research(
            image_bytes=cand_bytes,
            filename=file.filename,
            asset_id=asset_id,
            reference_image_bytes=ref_bytes,
            reference_image_url=reference_url,
            title=title,
            max_results=max_results
        )
    finally:
        if cand_path.exists():
            cand_path.unlink()
        if ref_path and ref_path.exists():
            ref_path.unlink()


@router.post("/api/v1/research/video", response_model=ResearchReport, tags=["Research"])
async def research_video(
    file: UploadFile = File(..., description="Candidate video file"),
    asset_id: Optional[str] = Form(None),
    title: Optional[str] = Form(None),
    max_results: Optional[int] = Form(None),
    coordinator: ResearchCoordinator = Depends(get_research_coordinator),
    _: bool = Depends(verify_internal_service_token)
):
    """
    Module 3: Video Provenance Research.
    Extracts keyframes using OpenCV, hashes timestamps, discovers related published videos.
    """
    video_path = await save_upload_to_temp_file(file, ALLOWED_VIDEO_EXTENSIONS)
    try:
        return await coordinator.video_service.execute_video_research(
            video_path=video_path,
            title=title,
            asset_id=asset_id,
            max_results=max_results
        )
    finally:
        if video_path.exists():
            video_path.unlink()


@router.post("/api/v1/research/document", response_model=ResearchReport, tags=["Research"])
async def research_document(
    file: UploadFile = File(..., description="Candidate document (PDF or text)"),
    asset_id: Optional[str] = Form(None),
    title: Optional[str] = Form(None),
    reference_file: Optional[UploadFile] = File(None, description="Optional authentic reference PDF"),
    reference_text: Optional[str] = Form(None, description="Optional reference text string"),
    consent_to_external_search: bool = Form(False, description="User consent to search public terms if PII present"),
    max_results: Optional[int] = Form(None),
    coordinator: ResearchCoordinator = Depends(get_research_coordinator),
    _: bool = Depends(verify_internal_service_token)
):
    """
    Module 4: Document Verification Research.
    Safely extracts PDF text/metadata, guards confidential PII, performs RapidFuzz text similarity,
    and identifies official institutional domains without unauthorized database mockups.
    """
    doc_path = await save_upload_to_temp_file(file, ALLOWED_DOC_EXTENSIONS)
    ref_path = None
    try:
        if reference_file and reference_file.filename:
            ref_path = await save_upload_to_temp_file(reference_file, ALLOWED_DOC_EXTENSIONS)

        return await coordinator.doc_service.execute_document_research(
            document_path=doc_path,
            title=title,
            reference_doc_path=ref_path,
            reference_text=reference_text,
            consent_to_external_search=consent_to_external_search,
            asset_id=asset_id,
            max_results=max_results
        )
    finally:
        if doc_path.exists():
            doc_path.unlink()
        if ref_path and ref_path.exists():
            ref_path.unlink()


@router.post("/api/v1/research/auto", response_model=ResearchReport, tags=["Research"])
async def research_auto(
    request: Request,
    file: Optional[UploadFile] = File(None),
    asset_id: Optional[str] = Form(None),
    title: Optional[str] = Form(None),
    text: Optional[str] = Form(None),
    coordinator: ResearchCoordinator = Depends(get_research_coordinator),
    _: bool = Depends(verify_internal_service_token)
):
    """
    Multimodal Auto-Dispatch Endpoint.
    Automatically classifies inputs by content type and routes to the appropriate module.
    """
    # 1. If a file was uploaded in multipart form
    if file and file.filename:
        filename_lower = file.filename.lower()
        ext = Path(filename_lower).suffix

        if ext in ALLOWED_IMAGE_EXTENSIONS:
            return await research_image(
                file=file,
                asset_id=asset_id,
                title=title,
                reference_file=None,
                reference_url=None,
                max_results=None,
                coordinator=coordinator
            )
        elif ext in ALLOWED_VIDEO_EXTENSIONS:
            return await research_video(
                file=file,
                asset_id=asset_id,
                title=title,
                max_results=None,
                coordinator=coordinator
            )
        elif ext in ALLOWED_DOC_EXTENSIONS:
            return await research_document(
                file=file,
                asset_id=asset_id,
                title=title,
                reference_file=None,
                reference_text=None,
                consent_to_external_search=False,
                max_results=None,
                coordinator=coordinator
            )
        else:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail=f"Unsupported file extension '{ext}' for automatic research dispatch."
            )

    # 2. If text was provided in Form
    if text and text.strip():
        req = TextResearchRequest(text=text, title=title, asset_id=asset_id)
        return await coordinator.web_service.execute_text_research(
            text=req.text,
            title=req.title,
            asset_id=req.asset_id
        )

    # 3. Check if JSON payload was sent
    content_type = request.headers.get("content-type", "")
    if "application/json" in content_type:
        try:
            body = await request.json()
            json_text = body.get("text")
            if not json_text:
                raise HTTPException(
                    status_code=status.HTTP_400_BAD_REQUEST,
                    detail="JSON payload must include a non-empty 'text' field."
                )
            return await coordinator.web_service.execute_text_research(
                text=json_text,
                title=body.get("title"),
                metadata=body.get("metadata"),
                asset_id=body.get("asset_id"),
                max_results=body.get("max_results")
            )
        except json.JSONDecodeError:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="Malformed JSON body provided."
            )

    raise HTTPException(
        status_code=status.HTTP_400_BAD_REQUEST,
        detail="No file, text or JSON request body provided for auto research."
    )


@router.post("/api/v1/research/compare-reference", response_model=ReferenceCompareResponse, tags=["Comparison"])
async def compare_reference(
    request: Request,
    candidate_file: Optional[UploadFile] = File(None),
    reference_file: Optional[UploadFile] = File(None),
    asset_id: Optional[str] = Form(None),
    candidate_text: Optional[str] = Form(None),
    reference_text: Optional[str] = Form(None),
    coordinator: ResearchCoordinator = Depends(get_research_coordinator),
    _: bool = Depends(verify_internal_service_token)
):
    """
    Direct Reference Comparison Endpoint.
    Compares candidate assets vs reference assets bit-for-bit (SHA-256),
    perceptually (pHash), or textually (RapidFuzz).
    """
    # Handle JSON payload if present
    content_type = request.headers.get("content-type", "")
    if "application/json" in content_type:
        try:
            data = await request.json()
            return await coordinator.compare_references(
                candidate_text=data.get("candidate_text"),
                reference_text=data.get("reference_text"),
                asset_id=data.get("asset_id")
            )
        except json.JSONDecodeError:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="Malformed JSON body."
            )

    # Handle Form text
    if candidate_text is not None and reference_text is not None:
        return await coordinator.compare_references(
            candidate_text=candidate_text,
            reference_text=reference_text,
            asset_id=asset_id
        )

    # Handle File comparison
    if not candidate_file:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="candidate_file or candidate_text must be provided."
        )

    all_allowed = ALLOWED_IMAGE_EXTENSIONS | ALLOWED_VIDEO_EXTENSIONS | ALLOWED_DOC_EXTENSIONS
    cand_path = await save_upload_to_temp_file(candidate_file, all_allowed)
    ref_path = None
    try:
        cand_bytes = cand_path.read_bytes()
        ref_bytes = None
        if reference_file and reference_file.filename:
            ref_path = await save_upload_to_temp_file(reference_file, all_allowed)
            ref_bytes = ref_path.read_bytes()

        return await coordinator.compare_references(
            candidate_bytes=cand_bytes,
            reference_bytes=ref_bytes,
            asset_id=asset_id
        )
    finally:
        if cand_path.exists():
            cand_path.unlink()
        if ref_path and ref_path.exists():
            ref_path.unlink()
