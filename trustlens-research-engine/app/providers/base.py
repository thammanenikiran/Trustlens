from abc import ABC, abstractmethod
from typing import Any, Dict, List, Optional
from app.schemas.research import ProviderStatus, SourceItem


class BaseSearchProvider(ABC):
    """Abstract base class for web search intelligence providers."""
    
    @property
    @abstractmethod
    def provider_name(self) -> str:
        pass
        
    @abstractmethod
    def is_configured(self) -> bool:
        """Returns True if the provider has valid configuration/credentials."""
        pass
        
    @abstractmethod
    def get_status(self) -> ProviderStatus:
        """Returns current operational status of the provider."""
        pass
        
    @abstractmethod
    async def search(
        self,
        query: str,
        max_results: int = 10
    ) -> Dict[str, Any]:
        """
        Executes a real web search query.
        Returns a dict containing:
        - status: ProviderStatus
        - results: List[SourceItem]
        - error_message: Optional[str]
        """
        pass


class BaseVisionProvider(ABC):
    """Abstract base class for visual provenance and reverse image providers."""
    
    @property
    @abstractmethod
    def provider_name(self) -> str:
        pass
        
    @abstractmethod
    def is_configured(self) -> bool:
        pass
        
    @abstractmethod
    def get_status(self) -> ProviderStatus:
        pass
        
    @abstractmethod
    async def detect_web_entities(
        self,
        image_bytes: bytes,
        max_results: int = 10
    ) -> Dict[str, Any]:
        """
        Executes reverse image lookup / web detection.
        Returns a dict containing:
        - status: ProviderStatus
        - matching_images: List[Dict[str, Any]]
        - pages_with_matches: List[Dict[str, Any]]
        - visually_similar_images: List[Dict[str, Any]]
        - best_guess_labels: List[str]
        - error_message: Optional[str]
        """
        pass
