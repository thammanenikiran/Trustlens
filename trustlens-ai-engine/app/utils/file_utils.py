"""Secure file handling, streamed hashing, and binary magic-byte type detection."""
import os
import hashlib
import tempfile
import uuid
from pathlib import Path
from contextlib import contextmanager
from typing import Generator, Tuple, Optional
import filetype
from fastapi import UploadFile
from app.core.config import settings
from app.core.exceptions import FileValidationError


# Known binary signatures for forensic verification
FILE_SIGNATURES = {
    "image/jpeg": [b"\xFF\xD8\xFF"],
    "image/png": [b"\x89PNG\r\n\x1a\n"],
    "image/gif": [b"GIF87a", b"GIF89a"],
    "image/webp": [b"RIFF"],  # Further checked with WEBP at offset 8
    "image/tiff": [b"II*\x00", b"MM\x00*"],
    "image/bmp": [b"BM"],
    "application/pdf": [b"%PDF-"],
    "video/mp4": [b"ftyp"],   # Checked at offset 4
    "video/x-matroska": [b"\x1a\x45\xdf\xa3"],
    "video/webm": [b"\x1a\x45\xdf\xa3"],
    "video/x-msvideo": [b"RIFF"], # Checked with AVI at offset 8
    "video/quicktime": [b"moov", b"mdat", b"wide"]
}


def compute_sha256_stream(file_path: Path, chunk_size: int = 65536) -> str:
    """Compute SHA-256 hash by streaming chunks to avoid loading large files entirely in RAM."""
    sha256 = hashlib.sha256()
    with open(file_path, "rb") as f:
        while chunk := f.read(chunk_size):
            sha256.update(chunk)
    return sha256.hexdigest().lower()


def detect_file_type_from_bytes(header_bytes: bytes, filename: Optional[str] = None) -> Tuple[str, str]:
    """Inspect magic header bytes to determine genuine MIME type and extension.
    Does not rely on client-supplied Content-Type header.
    """
    if not header_bytes:
        raise FileValidationError("File is empty (0 bytes).")

    # Use filetype library first
    kind = filetype.guess(header_bytes)
    if kind is not None:
        return kind.mime, f".{kind.extension}"

    # Manual magic header fallback
    if header_bytes.startswith(b"%PDF-"):
        return "application/pdf", ".pdf"
    if header_bytes.startswith(b"\xFF\xD8\xFF"):
        return "image/jpeg", ".jpg"
    if header_bytes.startswith(b"\x89PNG\r\n\x1a\n"):
        return "image/png", ".png"
    if header_bytes.startswith(b"GIF87a") or header_bytes.startswith(b"GIF89a"):
        return "image/gif", ".gif"
    if header_bytes.startswith(b"BM"):
        return "image/bmp", ".bmp"
    if header_bytes.startswith(b"RIFF") and len(header_bytes) >= 12:
        if header_bytes[8:12] == b"WEBP":
            return "image/webp", ".webp"
        if header_bytes[8:12] == b"AVI ":
            return "video/x-msvideo", ".avi"
    if len(header_bytes) >= 12 and header_bytes[4:8] == b"ftyp":
        return "video/mp4", ".mp4"
    if header_bytes.startswith(b"\x1a\x45\xdf\xa3"):
        return "video/webm", ".webm"

    # Fallback to extension if safe or generic octet-stream
    ext = Path(filename).suffix.lower() if filename else ""
    if ext in [".pdf", ".png", ".jpg", ".jpeg", ".mp4", ".avi", ".mkv", ".mov"]:
        # Mismatched or non-standard container
        return f"application/octet-stream", ext

    return "application/octet-stream", ext or ".bin"


@contextmanager
def secure_temp_file(
    upload_file: UploadFile,
    max_size: int,
    allowed_categories: list[str]
) -> Generator[Tuple[Path, str, int, str], None, None]:
    """Context manager to securely write an uploaded file to a temporary file.
    Validates size and magic bytes on the fly.
    Guarantees cleanup upon exiting the context.
    Yields (temp_path, mime_type, file_size, sha256_hash).
    """
    temp_dir = settings.TEMP_DIR or tempfile.gettempdir()
    os.makedirs(temp_dir, exist_ok=True)
    temp_filename = f"trustlens_{uuid.uuid4().hex}.tmp"
    temp_path = Path(temp_dir) / temp_filename

    sha256 = hashlib.sha256()
    total_bytes = 0
    header_bytes = b""
    chunk_size = 65536

    try:
        with open(temp_path, "wb") as f_out:
            while True:
                chunk = upload_file.file.read(chunk_size)
                if not chunk:
                    break
                total_bytes += len(chunk)
                if total_bytes > max_size:
                    raise FileValidationError(
                        f"File size exceeds maximum permitted limit of {max_size / (1024*1024):.1f} MB."
                    )
                if len(header_bytes) < 4096:
                    header_bytes += chunk[: 4096 - len(header_bytes)]
                sha256.update(chunk)
                f_out.write(chunk)

        if total_bytes == 0:
            raise FileValidationError("Uploaded file is empty (0 bytes).")

        mime_type, ext = detect_file_type_from_bytes(header_bytes, upload_file.filename)
        
        # Category validation
        category_matched = False
        for category in allowed_categories:
            if category == "image" and (mime_type.startswith("image/") or ext in [".jpg", ".jpeg", ".png", ".webp", ".bmp", ".gif", ".tiff"]):
                category_matched = True
                break
            elif category == "video" and (mime_type.startswith("video/") or ext in [".mp4", ".avi", ".mkv", ".mov", ".webm"]):
                category_matched = True
                break
            elif category == "document" and (mime_type == "application/pdf" or mime_type.startswith("image/") or ext in [".pdf", ".png", ".jpg", ".jpeg"]):
                category_matched = True
                break
            elif category == "auto":
                category_matched = True
                break

        if not category_matched:
            raise FileValidationError(
                f"File format '{mime_type}' is not supported for requested analysis category ({allowed_categories})."
            )

        yield temp_path, mime_type, total_bytes, sha256.hexdigest().lower()

    finally:
        if temp_path.exists():
            try:
                temp_path.unlink()
            except Exception:
                pass
