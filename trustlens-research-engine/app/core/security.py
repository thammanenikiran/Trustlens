import os
import secrets
import tempfile
from pathlib import Path
from typing import Optional, Set
from fastapi import Header, HTTPException, status, UploadFile
from app.core.config import settings

# Allowed file extensions per research category
ALLOWED_IMAGE_EXTENSIONS: Set[str] = {".jpg", ".jpeg", ".png", ".webp", ".bmp", ".tiff", ".gif"}
ALLOWED_VIDEO_EXTENSIONS: Set[str] = {".mp4", ".avi", ".mov", ".mkv", ".webm"}
ALLOWED_DOC_EXTENSIONS: Set[str] = {".pdf", ".txt"}


def verify_internal_service_token(
    x_internal_token: Optional[str] = Header(None, alias="X-Internal-Token"),
    authorization: Optional[str] = Header(None, alias="Authorization"),
) -> bool:
    """
    Verifies that the incoming request has a valid internal service token
    if INTERNAL_SERVICE_TOKEN is configured in the environment.
    If INTERNAL_SERVICE_TOKEN is not set or empty, authentication is bypassed
    for local microservice execution.
    """
    expected_token = settings.INTERNAL_SERVICE_TOKEN
    if not expected_token:
        # Authentication disabled or not required
        return True
    
    # Check X-Internal-Token header
    if x_internal_token and secrets.compare_digest(x_internal_token, expected_token):
        return True
    
    # Check Bearer authorization header
    if authorization and authorization.startswith("Bearer "):
        bearer_token = authorization[7:].strip()
        if secrets.compare_digest(bearer_token, expected_token):
            return True
            
    raise HTTPException(
        status_code=status.HTTP_401_UNAUTHORIZED,
        detail="Invalid or missing internal service token.",
        headers={"WWW-Authenticate": "Bearer"},
    )


def validate_file_extension(filename: str, allowed_extensions: Set[str]) -> str:
    """Validates that a filename has one of the allowed extensions."""
    if not filename:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Filename cannot be empty."
        )
    ext = Path(filename).suffix.lower()
    if ext not in allowed_extensions:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail=f"Unsupported file format '{ext}'. Allowed formats: {', '.join(sorted(allowed_extensions))}"
        )
    return ext


async def save_upload_to_temp_file(
    upload_file: UploadFile,
    allowed_extensions: Set[str],
    max_bytes: int = settings.MAX_UPLOAD_SIZE_BYTES
) -> Path:
    """
    Safely reads an uploaded file chunk-by-chunk, enforces the maximum upload limit,
    and writes it to a temporary file. Returns the Path to the temporary file.
    Caller is responsible for cleaning up the temporary file.
    """
    validate_file_extension(upload_file.filename or "unknown", allowed_extensions)
    
    ext = Path(upload_file.filename or "file").suffix.lower()
    temp_fd, temp_path_str = tempfile.mkstemp(suffix=ext, prefix="trustlens_upload_")
    temp_path = Path(temp_path_str)
    
    total_bytes = 0
    try:
        with os.fdopen(temp_fd, "wb") as f:
            while True:
                chunk = await upload_file.read(64 * 1024)
                if not chunk:
                    break
                total_bytes += len(chunk)
                if total_bytes > max_bytes:
                    raise HTTPException(
                        status_code=status.HTTP_413_REQUEST_ENTITY_TOO_LARGE,
                        detail=f"Upload exceeded maximum allowed size of {max_bytes} bytes ({max_bytes / (1024*1024):.1f} MB)."
                    )
                f.write(chunk)
        
        if total_bytes == 0:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="Uploaded file is empty (0 bytes)."
            )
            
        return temp_path
    except Exception:
        if temp_path.exists():
            try:
                temp_path.unlink()
            except OSError:
                pass
        raise
