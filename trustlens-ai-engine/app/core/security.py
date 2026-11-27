"""Security utilities: API key verification, path sanitization, and MIME validation."""
import re
from pathlib import Path
from fastapi import Header, HTTPException, status
from app.core.config import settings
from app.core.logging import logger


def verify_internal_auth(
    x_api_key: str | None = Header(None, alias="X-API-Key"),
    x_internal_token: str | None = Header(None, alias="X-Internal-Token")
) -> bool:
    """Validate internal service communication key if configured.
    If INTERNAL_API_KEY is unset or empty, local communication is permitted by default.
    """
    if not settings.INTERNAL_API_KEY:
        return True

    token = x_api_key or x_internal_token
    if not token or token != settings.INTERNAL_API_KEY:
        logger.warning("Unauthorized access attempt: invalid or missing internal API key")
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Unauthorized: Invalid or missing internal service token"
        )
    return True


def sanitize_filename(filename: str) -> str:
    """Prevent directory traversal attacks by extracting base filename and removing illegal characters."""
    if not filename:
        return "unnamed_file"
    
    # Strip any directory path components
    cleaned = Path(filename).name
    # Keep only alphanumeric, dot, underscore, and hyphen
    cleaned = re.sub(r"[^a-zA-Z0-9._-]", "_", cleaned)
    if not cleaned or cleaned.startswith("."):
        cleaned = f"file_{cleaned}"
    return cleaned
