"""Fixtures creating real test files for Image, Video, Document, and Hash forensics."""
import io
import pytest
from pathlib import Path
import numpy as np
import cv2
from PIL import Image, ImageDraw
import pymupdf
from fastapi.testclient import TestClient

from app.main import app


@pytest.fixture(scope="session")
def client():
    return TestClient(app)


@pytest.fixture(scope="session")
def test_files_dir(tmp_path_factory) -> Path:
    base = tmp_path_factory.mktemp("test_media")
    return base


@pytest.fixture(scope="session")
def sample_jpeg(test_files_dir: Path) -> Path:
    """Generate a real JPEG with EXIF tags and gradient textures."""
    img_path = test_files_dir / "sample_authentic.jpg"
    img = Image.new("RGB", (320, 240), color=(120, 150, 180))
    draw = ImageDraw.Draw(img)
    # Add patterns and shapes
    draw.rectangle([20, 20, 100, 100], fill=(200, 50, 50), outline=(255, 255, 255))
    draw.ellipse([140, 50, 260, 170], fill=(50, 180, 80), outline=(0, 0, 0))
    draw.text((40, 150), "TrustLens Forensic Baseline", fill=(255, 255, 255))
    
    # Save with JPEG quality 95
    img.save(img_path, format="JPEG", quality=95)
    return img_path


@pytest.fixture(scope="session")
def sample_cloned_jpeg(test_files_dir: Path) -> Path:
    """Generate an image with an intentionally cloned region for copy-move testing."""
    img_path = test_files_dir / "sample_copy_move.jpg"
    img = Image.new("RGB", (400, 300), color=(240, 240, 240))
    draw = ImageDraw.Draw(img)

    # Draw complex distinct pattern
    for i in range(10):
        draw.line([(30 + i * 5, 30), (30 + i * 5, 100)], fill=(i * 20, 100, 200), width=2)
        draw.point((40 + i * 4, 50), fill=(255, 0, 0))
    
    # Clone the exact patch to another location
    patch = img.crop((25, 25, 85, 105))
    img.paste(patch, (220, 150))
    img.save(img_path, format="JPEG", quality=95)
    return img_path


@pytest.fixture(scope="session")
def sample_video(test_files_dir: Path) -> Path:
    """Generate a valid MP4 video stream with 45 frames and a deliberate scene transition."""
    vid_path = test_files_dir / "sample_video.mp4"
    fourcc = cv2.VideoWriter_fourcc(*"mp4v")
    fps = 15.0
    width, height = 160, 120
    out = cv2.VideoWriter(str(vid_path), fourcc, fps, (width, height))

    try:
        # Scene 1: Blue background with moving red square (Frames 0 to 25)
        for i in range(25):
            frame = np.full((height, width, 3), (200, 100, 50), dtype=np.uint8)
            cv2.rectangle(frame, (10 + i * 3, 20), (40 + i * 3, 50), (0, 0, 255), -1)
            out.write(frame)

        # Scene cut / transition: Green background (Frames 26 to 45)
        for i in range(20):
            frame = np.full((height, width, 3), (50, 180, 50), dtype=np.uint8)
            cv2.circle(frame, (80, 60), 20, (255, 255, 255), -1)
            out.write(frame)
    finally:
        out.release()

    return vid_path


@pytest.fixture(scope="session")
def sample_pdf(test_files_dir: Path) -> Path:
    """Generate a genuine multi-page PDF document with text, metadata, and embedded image."""
    pdf_path = test_files_dir / "sample_doc.pdf"
    doc = pymupdf.open()
    
    # Page 1: Text and header
    page1 = doc.new_page(width=595, height=842)
    page1.insert_text((50, 72), "TRUSTLENS AUDIT REPORT", fontsize=18)
    page1.insert_text((50, 120), "This is an authentic verified document created for digital forensics evaluation.", fontsize=11)
    page1.insert_text((50, 150), "Document Reference: TL-2026-X99", fontsize=10)

    # Insert an embedded image on page 1
    sample_img = Image.new("RGB", (100, 100), color=(70, 130, 180))
    img_bytes = io.BytesIO()
    sample_img.save(img_bytes, format="PNG")
    page1.insert_image(pymupdf.Rect(50, 200, 150, 300), stream=img_bytes.getvalue())

    # Set document metadata
    doc.set_metadata({
        "title": "TrustLens Audit Report",
        "author": "Forensic Specialist",
        "creator": "TrustLens Engine TestSuite",
        "producer": "PyMuPDF PDF Generator"
    })

    doc.save(str(pdf_path))
    doc.close()
    return pdf_path


@pytest.fixture(scope="session")
def sample_pdf_with_signature(test_files_dir: Path) -> Path:
    """Generate a PDF containing standard PDF digital signature dictionary structures (/ByteRange, /Sig)."""
    pdf_path = test_files_dir / "sample_signed.pdf"
    doc = pymupdf.open()
    page = doc.new_page(width=595, height=842)
    page.insert_text((50, 100), "Digitally Signed Document Mock Structure", fontsize=14)

    # Save initial PDF
    raw_pdf = doc.tobytes()
    doc.close()

    # Append simulated digital signature dictionary markers (/Type /Sig, /ByteRange)
    sig_payload = (
        b"\n% TrustLens Digital Signature Marker\n"
        b"<< /Type /Sig /Filter /Adobe.PPKLite /Subtype /adbe.pkcs7.detached "
        b"/ByteRange [0 1000 1200 500] /Contents <308201> >>\n%%EOF\n"
    )
    with open(pdf_path, "wb") as f:
        f.write(raw_pdf + sig_payload)

    return pdf_path
