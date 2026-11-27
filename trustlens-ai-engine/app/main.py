"""TrustLens AI Forensic Engine - FastAPI Application Entry Point.
Provides multimodal forensic analysis, provenance verification, and integrity checking APIs.
"""
from contextlib import asynccontextmanager
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.core.config import settings
from app.core.logging import logger
from app.core.exceptions import (
    ForensicAnalysisError,
    forensic_exception_handler,
    general_exception_handler
)
from app.api.routes_health import router as health_router
from app.api.routes_analyze import router as analyze_router
from app.api.routes_verify import router as verify_router


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Lifespan event handler for application startup and shutdown."""
    logger.info(f"TrustLens AI Forensic Engine starting on http://{settings.HOST}:{settings.PORT}")
    logger.info("OpenAPI documentation available at http://127.0.0.1:8001/docs")
    yield
    logger.info("TrustLens AI Forensic Engine shutting down.")


def create_application() -> FastAPI:
    """Factory to create and configure the FastAPI application."""
    app = FastAPI(
        title=settings.APP_NAME,
        version=settings.APP_VERSION,
        description=(
            "TrustLens Multimodal AI Forensic Engine.\n\n"
            "Provides forensic analysis for images, videos, and documents, "
            "evaluating file integrity, compression inconsistencies, sensor noise distribution, "
            "copy-move cloning, temporal video continuity, and PDF structural authenticity."
        ),
        docs_url="/docs",
        redoc_url="/redoc",
        openapi_url="/openapi.json",
        lifespan=lifespan
    )

    # Configure CORS for local development and Spring Boot backend communication
    app.add_middleware(
        CORSMiddleware,
        allow_origins=["*"],
        allow_credentials=True,
        allow_methods=["*"],
        allow_headers=["*"],
    )

    # Register custom exception handlers
    app.add_exception_handler(ForensicAnalysisError, forensic_exception_handler)
    app.add_exception_handler(Exception, general_exception_handler)

    # Register API routers
    app.include_router(health_router)
    app.include_router(analyze_router)
    app.include_router(verify_router)

    return app


app = create_application()
