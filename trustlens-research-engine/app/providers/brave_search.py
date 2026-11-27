import time
from typing import Any, Dict, List, Optional
import httpx

from app.core.config import settings
from app.providers.base import BaseSearchProvider
from app.schemas.research import ProviderStatus, SourceItem
from app.utils.domain_analyzer import analyze_domain_authority, extract_domain


class BraveSearchProvider(BaseSearchProvider):
    """
    Real web search provider integrating Brave Search API v1.
    Never fabricates search results when API key is missing or calls fail.
    """
    
    BASE_URL = "https://api.search.brave.com/res/v1/web/search"
    
    def __init__(self, api_key: Optional[str] = None):
        self._api_key = api_key or settings.BRAVE_SEARCH_API_KEY

    @property
    def provider_name(self) -> str:
        return "brave_search"

    def is_configured(self) -> bool:
        return bool(self._api_key and self._api_key.strip())

    def get_status(self) -> ProviderStatus:
        if self.is_configured():
            return ProviderStatus.AVAILABLE
        return ProviderStatus.MISSING_CREDENTIALS

    async def search(
        self,
        query: str,
        max_results: int = settings.MAX_SEARCH_RESULTS
    ) -> Dict[str, Any]:
        if not self.is_configured():
            return {
                "status": ProviderStatus.MISSING_CREDENTIALS,
                "results": [],
                "error_message": "Brave Search API key is not configured (BRAVE_SEARCH_API_KEY). Real web search unavailable."
            }

        headers = {
            "Accept": "application/json",
            "Accept-Encoding": "gzip",
            "X-Subscription-Token": self._api_key.strip(),
            "User-Agent": settings.USER_AGENT
        }
        params = {
            "q": query.strip(),
            "count": min(max_results, 20),
            "safesearch": "moderate"
        }

        start_time = time.time()
        try:
            async with httpx.AsyncClient(timeout=settings.REQUEST_TIMEOUT) as client:
                response = await client.get(self.BASE_URL, headers=headers, params=params)
                
                if response.status_code == 401 or response.status_code == 403:
                    return {
                        "status": ProviderStatus.ERROR,
                        "results": [],
                        "error_message": f"Brave Search API authentication failed (HTTP {response.status_code}). Verify BRAVE_SEARCH_API_KEY."
                    }
                elif response.status_code != 200:
                    return {
                        "status": ProviderStatus.ERROR,
                        "results": [],
                        "error_message": f"Brave Search API error HTTP {response.status_code}: {response.text[:200]}"
                    }

                data = response.json()
                web_results = data.get("web", {}).get("results", [])
                
                sources: List[SourceItem] = []
                seen_urls = set()
                
                for item in web_results:
                    url = item.get("url", "")
                    if not url or url in seen_urls:
                        continue
                    seen_urls.add(url)
                    
                    domain = extract_domain(url)
                    is_official, category = analyze_domain_authority(url)
                    pub_date = item.get("page_age") or item.get("meta_url", {}).get("display_date")
                    
                    sources.append(SourceItem(
                        url=url,
                        title=item.get("title"),
                        publication_date=pub_date,
                        domain=domain,
                        is_official_domain=is_official,
                        domain_category=category,
                        snippet=item.get("description")
                    ))
                    
                    if len(sources) >= max_results:
                        break

                return {
                    "status": ProviderStatus.AVAILABLE,
                    "results": sources,
                    "error_message": None,
                    "duration_ms": round((time.time() - start_time) * 1000, 2)
                }

        except httpx.TimeoutException:
            return {
                "status": ProviderStatus.ERROR,
                "results": [],
                "error_message": f"Brave Search request timed out after {settings.REQUEST_TIMEOUT}s."
            }
        except Exception as e:
            return {
                "status": ProviderStatus.ERROR,
                "results": [],
                "error_message": f"Unexpected error during Brave Search execution: {str(e)}"
            }
