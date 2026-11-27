import logging
from contextlib import asynccontextmanager
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.api.routes import router
from app.core.config import settings

# Configure logging
logging.basicConfig(
    level=logging.DEBUG if settings.DEBUG else logging.INFO,
    format="%(asctime)s [%(levelname)s] %(name)s: %(message)s"
)
logger = logging.getLogger("trustlens-research-engine")


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Lifecycle startup and shutdown handler."""
    logger.info("Initializing TrustLens Research Engine (Port %s)...", settings.RESEARCH_PORT)
    logger.info("Brave Search Configured: %s", bool(settings.BRAVE_SEARCH_API_KEY))
    logger.info("Google Vision Configured: %s", bool(settings.GOOGLE_APPLICATION_CREDENTIALS))
    yield
    logger.info("Shutting down TrustLens Research Engine.")


# Instantiate FastAPI application
app = FastAPI(
    title="TrustLens Research and Provenance Verification Engine",
    description=(
        "Microservice for intelligent web research, reverse image analysis, "
        "video provenance keyframing, and document verification."
    ),
    version="1.0.0",
    docs_url="/docs",
    redoc_url="/redoc",
    lifespan=lifespan
)

# Configure CORS for Spring Boot (Port 8080) and frontend microservices
app.add_middleware(
    CORSMiddleware,
    allow_origins=[
        "http://localhost:8080",
        "http://127.0.0.1:8080",
        "http://localhost:3000",
        "http://127.0.0.1:3000",
        "http://localhost:5173",
        "http://127.0.0.1:5173",
        "*"
    ],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Include API routes
app.include_router(router)
