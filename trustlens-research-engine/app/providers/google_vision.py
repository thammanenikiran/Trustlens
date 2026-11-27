import os
import time
from pathlib import Path
from typing import Any, Dict, List, Optional

from app.core.config import settings
from app.providers.base import BaseVisionProvider
from app.schemas.research import ProviderStatus


class GoogleVisionProvider(BaseVisionProvider):
    """
    Reverse image search provider utilizing Google Cloud Vision Web Detection.
    Reports missing credentials when credentials are not configured or file not found.
    Never fabricates results.
    """

    def __init__(self, credentials_path: Optional[str] = None):
        self._credentials_path = credentials_path or settings.GOOGLE_APPLICATION_CREDENTIALS
        self._client = None
        self._init_attempted = False

    @property
    def provider_name(self) -> str:
        return "google_cloud_vision"

    def is_configured(self) -> bool:
        if not self._credentials_path:
            return False
        return Path(self._credentials_path).is_file()

    def get_status(self) -> ProviderStatus:
        if self.is_configured():
            return ProviderStatus.AVAILABLE
        return ProviderStatus.MISSING_CREDENTIALS

    def _get_client(self):
        if self._client is not None:
            return self._client
        if not self.is_configured():
            return None
        try:
            # Set environment variable for google-auth library
            os.environ["GOOGLE_APPLICATION_CREDENTIALS"] = str(Path(self._credentials_path).resolve())
            from google.cloud import vision
            self._client = vision.ImageAnnotatorClient()
            return self._client
        except Exception:
            return None

    async def detect_web_entities(
        self,
        image_bytes: bytes,
        max_results: int = settings.MAX_SEARCH_RESULTS
    ) -> Dict[str, Any]:
        if not self.is_configured():
            return {
                "status": ProviderStatus.MISSING_CREDENTIALS,
                "matching_images": [],
                "pages_with_matches": [],
                "visually_similar_images": [],
                "best_guess_labels": [],
                "error_message": (
                    "Google Cloud Vision credentials are not configured (GOOGLE_APPLICATION_CREDENTIALS). "
                    "Reverse image lookup unavailable."
                )
            }

        client = self._get_client()
        if client is None:
            return {
                "status": ProviderStatus.ERROR,
                "matching_images": [],
                "pages_with_matches": [],
                "visually_similar_images": [],
                "best_guess_labels": [],
                "error_message": "Failed to initialize Google Cloud Vision client with configured credentials."
            }

        start_time = time.time()
        try:
            from google.cloud import vision
            image = vision.Image(content=image_bytes)
            
            # Request WebDetection
            response = client.web_detection(image=image)
            
            if response.error.message:
                return {
                    "status": ProviderStatus.ERROR,
                    "matching_images": [],
                    "pages_with_matches": [],
                    "visually_similar_images": [],
                    "best_guess_labels": [],
                    "error_message": f"Google Vision API error: {response.error.message}"
                }
                
            web_detection = response.web_detection
            
            # Extract full matching images
            full_matches = []
            if web_detection.full_matching_images:
                for img in web_detection.full_matching_images[:max_results]:
                    full_matches.append({
                        "url": img.url,
                        "match_type": "full_match"
                    })
                    
            # Extract partial matches
            partial_matches = []
            if web_detection.partial_matching_images:
                for img in web_detection.partial_matching_images[:max_results]:
                    partial_matches.append({
                        "url": img.url,
                        "match_type": "partial_match"
                    })
                    
            # Extract visually similar images
            visually_similar = []
            if web_detection.visually_similar_images:
                for img in web_detection.visually_similar_images[:max_results]:
                    visually_similar.append({
                        "url": img.url,
                        "match_type": "visually_similar"
                    })
                    
            # Extract pages with matching images
            pages = []
            if web_detection.pages_with_matching_images:
                for page in web_detection.pages_with_matching_images[:max_results]:
                    pages.append({
                        "url": page.url,
                        "page_title": page.page_title,
                        "full_matching_images": [img.url for img in page.full_matching_images],
                        "partial_matching_images": [img.url for img in page.partial_matching_images]
                    })
                    
            # Extract best guess labels
            labels = []
            if web_detection.best_guess_labels:
                labels = [label.label for label in web_detection.best_guess_labels]
                
            return {
                "status": ProviderStatus.AVAILABLE,
                "matching_images": full_matches + partial_matches,
                "pages_with_matches": pages,
                "visually_similar_images": visually_similar,
                "best_guess_labels": labels,
                "error_message": None,
                "duration_ms": round((time.time() - start_time) * 1000, 2)
            }
        except Exception as e:
            return {
                "status": ProviderStatus.ERROR,
                "matching_images": [],
                "pages_with_matches": [],
                "visually_similar_images": [],
                "best_guess_labels": [],
                "error_message": f"Error querying Google Vision API: {str(e)}"
            }
