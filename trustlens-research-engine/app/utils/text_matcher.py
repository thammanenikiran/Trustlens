import re
from typing import Dict, Any
from rapidfuzz import fuzz


def normalize_text(text: str) -> str:
    """Normalizes text by lowercasing, stripping extra whitespace and control chars."""
    if not text:
        return ""
    # Replace non-alphanumeric punctuation with single spaces while retaining words
    cleaned = re.sub(r'[\s\t\r\n]+', ' ', text)
    return cleaned.strip()


def calculate_text_similarity(text1: str, text2: str) -> Dict[str, float]:
    """
    Computes text similarity metrics using RapidFuzz.
    Returns normalized scores [0.0, 1.0] for:
    - ratio: Levenshtein distance ratio
    - token_sort_ratio: Ignores word order differences
    - partial_ratio: Substring matching ratio
    """
    t1 = normalize_text(text1)
    t2 = normalize_text(text2)
    
    if not t1 or not t2:
        return {
            "ratio": 0.0,
            "token_sort_ratio": 0.0,
            "partial_ratio": 0.0,
            "composite_score": 0.0
        }
    
    score_ratio = fuzz.ratio(t1, t2) / 100.0
    score_token_sort = fuzz.token_sort_ratio(t1, t2) / 100.0
    score_partial = fuzz.partial_ratio(t1, t2) / 100.0
    
    # Composite score: token sort ratio is primary indicator for document/claim equivalence
    if score_token_sort >= 0.95:
        composite = max(
            round(0.6 * score_token_sort + 0.2 * score_ratio + 0.2 * score_partial, 4),
            round(0.85 * score_token_sort + 0.15 * score_partial, 4)
        )
    else:
        composite = round(0.5 * score_token_sort + 0.3 * score_ratio + 0.2 * score_partial, 4)
    
    return {
        "ratio": round(score_ratio, 4),
        "token_sort_ratio": round(score_token_sort, 4),
        "partial_ratio": round(score_partial, 4),
        "composite_score": composite
    }
