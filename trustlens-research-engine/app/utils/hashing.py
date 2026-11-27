import hashlib
from pathlib import Path
from typing import Union


def compute_sha256_bytes(data: bytes) -> str:
    """Computes SHA-256 hexadecimal hash from bytes."""
    hasher = hashlib.sha256()
    hasher.update(data)
    return hasher.hexdigest().lower()


def compute_sha256_file(file_path: Union[str, Path]) -> str:
    """Computes SHA-256 hexadecimal hash from a file stream."""
    path = Path(file_path)
    hasher = hashlib.sha256()
    with open(path, "rb") as f:
        while chunk := f.read(65536):
            hasher.update(chunk)
    return hasher.hexdigest().lower()
