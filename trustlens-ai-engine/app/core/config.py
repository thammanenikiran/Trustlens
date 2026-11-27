"""Application settings and environment configuration."""
from typing import Optional
from pathlib import Path
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    APP_NAME: str = "TrustLens AI Forensic Engine"
    APP_VERSION: str = "1.0.0"
    DEBUG: bool = False
    HOST: str = "127.0.0.1"
    PORT: int = 8001

    # Security: optional API key/token for communication between Spring Boot backend and Python engine
    INTERNAL_API_KEY: Optional[str] = None

    # File size limits (in bytes)
    MAX_IMAGE_SIZE_BYTES: int = 30 * 1024 * 1024       # 30 MB
    MAX_VIDEO_SIZE_BYTES: int = 100 * 1024 * 1024     # 100 MB
    MAX_DOCUMENT_SIZE_BYTES: int = 50 * 1024 * 1024    # 50 MB

    # Processing dimension and frame limits to protect server resources
    MAX_IMAGE_DIMENSION: int = 8000                    # 8000x8000 max pixels
    MAX_VIDEO_SAMPLE_FRAMES: int = 120                 # Max sample frames analyzed per video
    MAX_PDF_PAGES: int = 50                            # Max pages analyzed per document
    PROCESSING_TIMEOUT_SECONDS: int = 120              # Max seconds per analysis task

    # Storage paths
    TEMP_DIR: Optional[str] = None
    MODELS_DIR: str = "models"

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        case_sensitive=True,
        extra="ignore"
    )

    @property
    def models_path(self) -> Path:
        return Path(self.MODELS_DIR).resolve()


settings = Settings()
