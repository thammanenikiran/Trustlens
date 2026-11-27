import ipaddress
import socket
from urllib.parse import urlparse
from typing import Optional, Set
import httpx

from app.core.config import settings


class SSRFValidationError(Exception):
    """Raised when a URL violates SSRF safety rules."""
    pass


class DownloadLimitExceededError(Exception):
    """Raised when an external download exceeds the permitted byte size."""
    pass


# Disallowed hostname keywords
DISALLOWED_HOSTNAMES: Set[str] = {
    "localhost",
    "metadata.google.internal",
    "metadata.internal",
    "instance-data",
}


def validate_url_against_ssrf(url: str) -> None:
    """
    Validates a URL against SSRF attacks:
    - Scheme must be strictly http or https
    - Host cannot be localhost or cloud metadata services
    - Host IP cannot be loopback, private, link-local, multicast, or reserved
    """
    if not url or not isinstance(url, str):
        raise SSRFValidationError("Empty or invalid URL provided.")
    
    parsed = urlparse(url.strip())
    
    # 1. Scheme check
    if parsed.scheme.lower() not in ("http", "https"):
        raise SSRFValidationError(f"Disallowed scheme '{parsed.scheme}'. Only HTTP and HTTPS are permitted.")
    
    hostname = parsed.hostname
    if not hostname:
        raise SSRFValidationError("URL contains no valid hostname.")
    
    hostname_lower = hostname.lower()
    
    # 2. Known sensitive hostnames check
    if hostname_lower in DISALLOWED_HOSTNAMES or hostname_lower.endswith(".localhost") or hostname_lower.endswith(".local") or hostname_lower.endswith(".internal"):
        raise SSRFValidationError(f"Access to internal/private host '{hostname}' is prohibited.")
    
    # 3. DNS resolution and IP verification
    try:
        # Resolve all addresses (both IPv4 and IPv6)
        addr_infos = socket.getaddrinfo(hostname, parsed.port or (443 if parsed.scheme == "https" else 80), proto=socket.IPPROTO_TCP)
    except socket.gaierror as e:
        raise SSRFValidationError(f"Could not resolve host '{hostname}': {str(e)}")
    
    if not addr_infos:
        raise SSRFValidationError(f"No IP addresses resolved for '{hostname}'.")
    
    for family, socktype, proto, canonname, sockaddr in addr_infos:
        ip_str = sockaddr[0]
        try:
            ip = ipaddress.ip_address(ip_str)
        except ValueError:
            raise SSRFValidationError(f"Invalid IP address resolved: {ip_str}")
        
        if ip.is_loopback:
            raise SSRFValidationError(f"Access to loopback IP '{ip_str}' is prohibited.")
        if ip.is_private:
            raise SSRFValidationError(f"Access to private IP range '{ip_str}' is prohibited.")
        if ip.is_link_local:
            raise SSRFValidationError(f"Access to link-local IP '{ip_str}' is prohibited.")
        if ip.is_multicast:
            raise SSRFValidationError(f"Access to multicast IP '{ip_str}' is prohibited.")
        if ip.is_reserved:
            raise SSRFValidationError(f"Access to reserved IP '{ip_str}' is prohibited.")
        if ip.is_unspecified:
            raise SSRFValidationError(f"Access to unspecified IP '{ip_str}' is prohibited.")


async def safe_fetch_bytes(
    url: str,
    max_bytes: int = settings.MAX_DOWNLOAD_SIZE_BYTES,
    timeout: float = settings.REQUEST_TIMEOUT
) -> bytes:
    """
    Safely fetches binary content from a remote URL with:
    - Pre-request SSRF validation
    - Redirect destination SSRF validation
    - Strict download size limiting
    - Explicit timeout
    """
    validate_url_against_ssrf(url)
    
    headers = {
        "User-Agent": settings.USER_AGENT,
        "Accept": "*/*",
    }
    
    # Use follow_redirects=False to inspect each redirect hop
    current_url = url
    max_redirects = 3
    redirect_count = 0
    
    async with httpx.AsyncClient(timeout=timeout, verify=True) as client:
        while True:
            validate_url_against_ssrf(current_url)
            
            async with client.stream("GET", current_url, headers=headers, follow_redirects=False) as response:
                # Handle redirects safely
                if response.status_code in (301, 302, 303, 307, 308):
                    redirect_count += 1
                    if redirect_count > max_redirects:
                        raise SSRFValidationError("Maximum redirect limit reached.")
                    
                    location = response.headers.get("location")
                    if not location:
                        raise SSRFValidationError("Redirect response missing Location header.")
                    
                    # Resolve relative redirect
                    current_url = str(response.url.join(location))
                    continue
                
                if response.status_code != 200:
                    raise httpx.HTTPStatusError(
                        f"Non-200 status code: {response.status_code}",
                        request=response.request,
                        response=response
                    )
                
                # Check declared content-length if present
                content_length = response.headers.get("content-length")
                if content_length and int(content_length) > max_bytes:
                    raise DownloadLimitExceededError(
                        f"Content length {content_length} bytes exceeds allowed limit of {max_bytes} bytes."
                    )
                
                # Stream content with size enforcement
                downloaded = bytearray()
                async for chunk in response.aiter_bytes(chunk_size=16384):
                    downloaded.extend(chunk)
                    if len(downloaded) > max_bytes:
                        raise DownloadLimitExceededError(
                            f"Downloaded content exceeded limit of {max_bytes} bytes."
                        )
                
                return bytes(downloaded)
