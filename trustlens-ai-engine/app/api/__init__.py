"""API routers for TrustLens AI Engine."""
from app.api.routes_health import router as health_router
from app.api.routes_analyze import router as analyze_router
from app.api.routes_verify import router as verify_router

__all__ = ["health_router", "analyze_router", "verify_router"]
