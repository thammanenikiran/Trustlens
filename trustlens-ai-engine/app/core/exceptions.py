"""Custom exceptions and HTTP exception handlers for the TrustLens AI Engine."""
from fastapi import Request, HTTPException, status
from fastapi.responses import JSONResponse
from app.core.logging import logger, sanitize_log_message


class ForensicAnalysisError(Exception):
    """Base exception for all forensic analysis errors."""
    def __init__(self, message: str, details: dict | None = None):
        super().__init__(message)
        self.message = message
        self.details = details or {}


class FileValidationError(ForensicAnalysisError):
    """Raised when file validation fails (type, size, corruption)."""
    pass


class ResourceLimitExceededError(ForensicAnalysisError):
    """Raised when dimensions, frame count, or page count exceeds limits."""
    pass


class CapabilityUnavailableError(ForensicAnalysisError):
    """Raised when a requested technique cannot be run due to missing tools/weights."""
    pass


async def forensic_exception_handler(request: Request, exc: ForensicAnalysisError):
    logger.error(f"ForensicAnalysisError on {request.url.path}: {sanitize_log_message(exc.message)}")
    return JSONResponse(
        status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
        content={
            "error": "ForensicAnalysisError",
            "message": exc.message,
            "details": exc.details
        }
    )


async def general_exception_handler(request: Request, exc: Exception):
    logger.exception(f"Unhandled exception on {request.url.path}: {str(exc)}")
    return JSONResponse(
        status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
        content={
            "error": "InternalServerError",
            "message": "An unexpected error occurred during forensic processing."
        }
    )
