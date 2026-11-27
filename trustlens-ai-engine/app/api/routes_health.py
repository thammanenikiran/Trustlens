"""Health check and system capabilities endpoints."""
import time
from datetime import datetime, timezone
from fastapi import APIRouter
from app.schemas.common import HealthResponse, CapabilitiesResponse
from app.services.orchestrator import orchestrator
from app.core.config import settings

router = APIRouter(tags=["System & Capabilities"])

START_TIME = time.time()


@router.get("/health", response_model=HealthResponse)
def get_health() -> HealthResponse:
    """Return AI engine operational status, uptime, and configuration."""
    uptime = round(time.time() - START_TIME, 2)
    return HealthResponse(
        status="UP",
        app_name=settings.APP_NAME,
        version=settings.APP_VERSION,
        timestamp=datetime.now(timezone.utc).isoformat(),
        uptime_seconds=uptime,
        environment="development" if settings.DEBUG else "production"
    )


@router.get("/api/v1/capabilities", response_model=CapabilitiesResponse)
def get_capabilities() -> CapabilitiesResponse:
    """Return available and unavailable forensic capabilities based on installed system tools."""
    return orchestrator.get_capabilities()
