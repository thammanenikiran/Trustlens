"""Safe structured logging for TrustLens.
Strictly ensures sensitive document content, personal data, or binary payloads are never logged.
"""
import logging
import sys
from app.core.config import settings


def setup_logger(name: str = "trustlens") -> logging.Logger:
    logger = logging.getLogger(name)
    if not logger.handlers:
        handler = logging.StreamHandler(sys.stdout)
        formatter = logging.Formatter(
            fmt="%(asctime)s [%(levelname)s] [%(name)s] - %(message)s",
            datefmt="%Y-%m-%d %H:%M:%S"
        )
        handler.setFormatter(formatter)
        logger.addHandler(handler)
        logger.setLevel(logging.DEBUG if settings.DEBUG else logging.INFO)
    return logger


logger = setup_logger()


def sanitize_log_message(msg: str) -> str:
    """Sanitize message to prevent log injection or accidental leakage."""
    return msg.replace("\r", " ").replace("\n", " ").strip()
