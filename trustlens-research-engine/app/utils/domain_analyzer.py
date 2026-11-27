from urllib.parse import urlparse
from typing import Optional, Tuple, Set

# Recognised official / authoritative TLD and domain patterns
GOV_SUFFIXES: Set[str] = {
    ".gov", ".gov.in", ".nic.in", ".gov.uk", ".gov.au", ".gov.ca",
    ".mil", ".mil.in", ".parliament.uk", ".india.gov.in"
}

ACADEMIC_SUFFIXES: Set[str] = {
    ".edu", ".ac.in", ".edu.in", ".ac.uk", ".edu.au", ".ac.jp", ".edu.cn"
}

KNOWN_OFFICIAL_DOMAINS: Set[str] = {
    "who.int", "un.org", "unesco.org", "worldbank.org",
    "iso.org", "ieee.org", "acm.org", "nature.com", "science.org",
    "pib.gov.in", "ugc.gov.in", "aicte-india.org", "digilocker.gov.in",
    "cbse.gov.in", "nta.ac.in", "nptel.ac.in"
}

KNOWN_NEWS_AGENCIES: Set[str] = {
    "reuters.com", "apnews.com", "bbc.com", "bbc.co.uk",
    "afp.com", "bloomberg.com", "thehindu.com", "pti.in", "ani.in"
}


def extract_domain(url: str) -> str:
    """Extracts lowercase domain name without 'www.' prefix from a URL."""
    try:
        parsed = urlparse(url)
        hostname = (parsed.hostname or "").lower()
        if hostname.startswith("www."):
            hostname = hostname[4:]
        return hostname
    except Exception:
        return ""


def analyze_domain_authority(url: str) -> Tuple[bool, Optional[str]]:
    """
    Determines if a domain is an official, government, academic, or verified authority.
    Returns (is_official, category_description).
    """
    domain = extract_domain(url)
    if not domain:
        return False, None
    
    # 1. Exact match against known official domains
    if domain in KNOWN_OFFICIAL_DOMAINS:
        return True, "Official Institution / Government Body"
    
    # 2. Check government domain suffixes
    for suffix in GOV_SUFFIXES:
        if domain == suffix.lstrip(".") or domain.endswith(suffix):
            return True, "Government / State Authority (.gov)"
            
    # 3. Check academic / education domain suffixes
    for suffix in ACADEMIC_SUFFIXES:
        if domain == suffix.lstrip(".") or domain.endswith(suffix):
            return True, "Accredited Academic / University Institution"
    
    # 4. Check recognized news wire agencies
    if domain in KNOWN_NEWS_AGENCIES:
        return True, "Recognized News Agency / Wire Service"
        
    # 5. Non-profit / Standard organization
    if domain.endswith(".org") or domain.endswith(".int"):
        return False, "International / Non-Profit Organization"
        
    return False, "Public Web Source"
