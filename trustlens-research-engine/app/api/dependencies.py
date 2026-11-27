from functools import lru_cache
from app.core.security import verify_internal_service_token
from app.services.research_coordinator import ResearchCoordinator


@lru_cache()
def get_research_coordinator() -> ResearchCoordinator:
    """Returns a singleton instance of ResearchCoordinator."""
    return ResearchCoordinator()
