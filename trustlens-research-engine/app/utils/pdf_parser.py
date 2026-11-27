import io
import re
from pathlib import Path
from typing import Any, Dict, List, Optional, Union
from pypdf import PdfReader


# Regex patterns for detecting potential PII / sensitive identifiers in documents
SENSITIVE_PATTERNS = {
    "aadhaar_number": re.compile(r'\b[2-9]{1}[0-9]{3}\s?[0-9]{4}\s?[0-9]{4}\b'),
    "pan_card": re.compile(r'\b[A-Z]{5}[0-9]{4}[A-Z]{1}\b'),
    "passport_number": re.compile(r'\b[A-PR-WYa-pr-wy][1-9]\d\s?\d{4}[1-9]\b'),
    "credit_card": re.compile(r'\b(?:4[0-9]{12}(?:[0-9]{3})?|5[1-5][0-9]{14}|3[47][0-9]{13})\b'),
}


class PDFParseResult:
    def __init__(
        self,
        full_text: str,
        page_count: int,
        metadata: Dict[str, Any],
        detected_sensitive_fields: List[str],
        is_encrypted: bool
    ):
        self.full_text = full_text
        self.page_count = page_count
        self.metadata = metadata
        self.detected_sensitive_fields = detected_sensitive_fields
        self.is_encrypted = is_encrypted


def extract_pdf_data(pdf_input: Union[bytes, str, Path]) -> PDFParseResult:
    """
    Extracts text, metadata, and performs sensitive entity detection on a PDF.
    Does not transmit document content anywhere.
    """
    if isinstance(pdf_input, bytes):
        stream = io.BytesIO(pdf_input)
    else:
        stream = open(pdf_input, "rb")
        
    try:
        reader = PdfReader(stream)
        page_count = len(reader.pages)
        is_encrypted = reader.is_encrypted
        
        # Extract metadata
        raw_meta = reader.metadata or {}
        metadata = {}
        for key in ["/Title", "/Author", "/Subject", "/Creator", "/Producer", "/CreationDate", "/ModDate"]:
            val = raw_meta.get(key)
            if val is not None:
                metadata[key.lstrip("/")] = str(val)
        
        # Extract text across pages
        text_parts = []
        for idx, page in enumerate(reader.pages):
            try:
                page_text = page.extract_text() or ""
                if page_text:
                    text_parts.append(page_text)
            except Exception:
                continue
                
        full_text = "\n".join(text_parts)
        
        # Scan for sensitive identifiers (Aadhaar, PAN, Passport, Credit Card)
        detected_sensitive = []
        for name, pattern in SENSITIVE_PATTERNS.items():
            if pattern.search(full_text):
                detected_sensitive.append(name)
                
        return PDFParseResult(
            full_text=full_text,
            page_count=page_count,
            metadata=metadata,
            detected_sensitive_fields=detected_sensitive,
            is_encrypted=is_encrypted
        )
    finally:
        if not isinstance(pdf_input, bytes):
            stream.close()
