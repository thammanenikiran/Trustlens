import os
from typing import Optional
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """Application configuration with validation and default fallbacks."""
    
    # Server settings
    RESEARCH_PORT: int = 8002
    RESEARCH_HOST: str = "127.0.0.1"
    DEBUG: bool = False
    
    # Service Authentication
    INTERNAL_SERVICE_TOKEN: Optional[str] = None
    
    # External Providers
    BRAVE_SEARCH_API_KEY: Optional[str] = None
    GOOGLE_APPLICATION_CREDENTIALS: Optional[str] = None
    
    # Research Parameters
    MAX_SEARCH_RESULTS: int = 10
    REQUEST_TIMEOUT: float = 15.0
    
    # Download and Upload limits (in bytes)
    MAX_DOWNLOAD_SIZE_BYTES: int = 10 * 1024 * 1024  # 10 MB
    MAX_UPLOAD_SIZE_BYTES: int = 25 * 1024 * 1024    # 25 MB
    
    # Video extraction settings
    MAX_KEYFRAMES_EXTRACTED: int = 5
    KEYFRAME_SIMILARITY_THRESHOLD: float = 0.85
    
    # Network User Agent
    USER_AGENT: str = "TrustLens-ResearchEngine/1.0 (+https://trustlens.internal)"

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore"
    )


settings = Settings()
