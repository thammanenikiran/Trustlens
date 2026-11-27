import io
from pathlib import Path
from typing import Optional, Tuple, Union
from PIL import Image
import imagehash


def compute_perceptual_hashes(
    image_input: Union[bytes, str, Path, Image.Image]
) -> Tuple[Optional[str], Optional[str], Optional[str]]:
    """
    Computes perceptual hashes (pHash, dHash, aHash) for an image.
    Returns (phash_str, dhash_str, ahash_str) or (None, None, None) on error.
    """
    try:
        if isinstance(image_input, bytes):
            img = Image.open(io.BytesIO(image_input))
        elif isinstance(image_input, (str, Path)):
            img = Image.open(image_input)
        elif isinstance(image_input, Image.Image):
            img = image_input
        else:
            return None, None, None
        
        # Convert to RGB if necessary
        if img.mode not in ("RGB", "L"):
            img = img.convert("RGB")
        
        phash_val = str(imagehash.phash(img))
        dhash_val = str(imagehash.dhash(img))
        ahash_val = str(imagehash.average_hash(img))
        return phash_val, dhash_val, ahash_val
    except Exception:
        return None, None, None


def compare_perceptual_hashes(hash1: str, hash2: str) -> float:
    """
    Compares two hexadecimal perceptual hashes of length 16 (64 bits).
    Returns normalized similarity score in range [0.0, 1.0].
    Score 1.0 = identical perceptual hash.
    """
    try:
        h1 = imagehash.hex_to_hash(hash1)
        h2 = imagehash.hex_to_hash(hash2)
        hamming_distance = h1 - h2  # Difference in bits (0 to 64)
        similarity = max(0.0, 1.0 - (hamming_distance / 64.0))
        return round(similarity, 4)
    except Exception:
        return 0.0
