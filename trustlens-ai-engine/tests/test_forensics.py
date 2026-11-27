"""Comprehensive test suite for TrustLens AI Forensic Engine.
Validates Image, Video, Document, SHA-256, and pairwise comparison endpoints.
"""
import pytest
from pathlib import Path
from fastapi.testclient import TestClient

from app.utils.file_utils import compute_sha256_stream
from app.schemas.common import VerdictType, ProvenanceStatus


def test_health_endpoint(client: TestClient):
    """Verify GET /health returns UP with valid version and uptime."""
    response = client.get("/health")
    assert response.status_code == 200
    data = response.json()
    assert data["status"] == "UP"
    assert data["app_name"] == "TrustLens AI Forensic Engine"
    assert data["version"] == "1.0.0"
    assert "uptime_seconds" in data
    assert data["uptime_seconds"] >= 0


def test_capabilities_endpoint(client: TestClient):
    """Verify GET /api/v1/capabilities lists available and unavailable capabilities."""
    response = client.get("/api/v1/capabilities")
    assert response.status_code == 200
    data = response.json()
    assert "available_capabilities" in data
    assert "unavailable_capabilities" in data
    assert "system_environment" in data
    
    avail_names = [c["name"] for c in data["available_capabilities"]]
    assert "file_signature_validation" in avail_names
    assert "sha256_streaming_integrity" in avail_names
    assert "error_level_analysis" in avail_names
    assert "noise_inconsistency_analysis" in avail_names
    assert "copy_move_detection" in avail_names
    assert "perceptual_hashing" in avail_names
    assert "pdf_structure_and_metadata" in avail_names


def test_verify_hash_exact_match(client: TestClient, sample_jpeg: Path):
    """Verify POST /api/v1/verify/hash confirms exact SHA-256 match."""
    true_hash = compute_sha256_stream(sample_jpeg)
    with open(sample_jpeg, "rb") as f:
        response = client.post(
            "/api/v1/verify/hash",
            files={"file": ("sample.jpg", f, "image/jpeg")},
            data={"reference_hash": true_hash}
        )
    assert response.status_code == 200
    res = response.json()
    assert res["computed_sha256"] == true_hash
    assert res["is_match"] is True
    assert res["provenance_status"] == ProvenanceStatus.VERIFIED_EXACT_MATCH


def test_verify_hash_mismatch(client: TestClient, sample_jpeg: Path):
    """Verify POST /api/v1/verify/hash correctly detects hash mismatch."""
    fake_hash = "0000000000000000000000000000000000000000000000000000000000000000"
    with open(sample_jpeg, "rb") as f:
        response = client.post(
            "/api/v1/verify/hash",
            files={"file": ("sample.jpg", f, "image/jpeg")},
            data={"reference_hash": fake_hash}
        )
    assert response.status_code == 200
    res = response.json()
    assert res["is_match"] is False
    assert res["provenance_status"] == ProvenanceStatus.HASH_MISMATCH


def test_analyze_image_authentic(client: TestClient, sample_jpeg: Path):
    """Verify POST /api/v1/analyze/image executes all forensic techniques and outputs structured report."""
    true_hash = compute_sha256_stream(sample_jpeg)
    with open(sample_jpeg, "rb") as f:
        response = client.post(
            "/api/v1/analyze/image",
            files={"file": ("sample_authentic.jpg", f, "image/jpeg")},
            data={"asset_id": "ASSET-IMG-101", "reference_hash": true_hash}
        )
    assert response.status_code == 200
    report = response.json()
    assert report["asset_id"] == "ASSET-IMG-101"
    assert report["file_type"] == "image/jpeg"
    assert report["sha256_hash"] == true_hash
    assert report["reference_integrity_result"]["matches_reference"] is True
    assert report["reference_integrity_result"]["provenance_status"] == ProvenanceStatus.VERIFIED_EXACT_MATCH
    
    # Check techniques executed
    techs = report["forensic_techniques_executed"]
    assert "file_signature_validation" in techs
    assert "dimensions_compression_analysis" in techs
    assert "error_level_analysis" in techs
    assert "noise_inconsistency_analysis" in techs
    assert "perceptual_hashing" in techs

    # Check evidence references
    evidence_types = [e["type"] for e in report["evidence_references"]]
    assert "ELA_MASK" in evidence_types
    assert "NOISE_MAP" in evidence_types

    # Check overall assessment
    assert report["overall_assessment"]["verdict"] in [
        VerdictType.AUTHENTIC_MATCH,
        VerdictType.NO_TAMPERING_DETECTED_HEURISTIC
    ]
    assert len(report["overall_assessment"]["caveats"]) > 0


def test_analyze_video(client: TestClient, sample_video: Path):
    """Verify POST /api/v1/analyze/video samples frames, detects scene cuts, and reports timestamps."""
    with open(sample_video, "rb") as f:
        response = client.post(
            "/api/v1/analyze/video",
            files={"file": ("test_stream.mp4", f, "video/mp4")},
            data={"asset_id": "ASSET-VID-202"}
        )
    assert response.status_code == 200
    report = response.json()
    assert report["asset_id"] == "ASSET-VID-202"
    assert report["file_type"] == "video/mp4"
    assert "stream" in report["extracted_metadata"]
    assert report["extracted_metadata"]["stream"]["total_frames"] == 45
    assert report["extracted_metadata"]["stream"]["fps"] == 15.0
    
    # Check scene transition detection
    tc = report["extracted_metadata"]["temporal_consistency"]
    assert "scene_transitions_detected" in tc
    assert tc["scene_transitions_detected"] >= 1

    # Check keyframe evidence
    keyframe_refs = [e for e in report["evidence_references"] if e["type"] == "KEYFRAME"]
    assert len(keyframe_refs) > 0
    assert "timestamp" in keyframe_refs[0]


def test_analyze_document_pdf(client: TestClient, sample_pdf: Path):
    """Verify POST /api/v1/analyze/document extracts metadata, structure, fonts, and renders pages."""
    with open(sample_pdf, "rb") as f:
        response = client.post(
            "/api/v1/analyze/document",
            files={"file": ("report.pdf", f, "application/pdf")},
            data={"asset_id": "ASSET-DOC-303"}
        )
    assert response.status_code == 200
    report = response.json()
    assert report["asset_id"] == "ASSET-DOC-303"
    assert report["file_type"] == "application/pdf"
    assert report["extracted_metadata"]["page_count"] == 1
    assert "metadata" in report["extracted_metadata"]
    assert report["extracted_metadata"]["metadata"]["title"] == "TrustLens Audit Report"
    assert report["extracted_metadata"]["embedded_images"]["total_embedded_images"] == 1

    # Page render evidence
    render_refs = [e for e in report["evidence_references"] if e["type"] == "PAGE_RENDER"]
    assert len(render_refs) == 1
    assert render_refs[0]["page_number"] == 1


def test_analyze_document_with_signature_markers(client: TestClient, sample_pdf_with_signature: Path):
    """Verify POST /api/v1/analyze/document detects signature dictionary and issues PKI disclaimer."""
    with open(sample_pdf_with_signature, "rb") as f:
        response = client.post(
            "/api/v1/analyze/document",
            files={"file": ("signed.pdf", f, "application/pdf")}
        )
    assert response.status_code == 200
    report = response.json()
    sig_meta = report["extracted_metadata"]["digital_signature"]
    assert sig_meta["signature_dictionary_present"] is True
    assert sig_meta["cryptographic_validity_verified"] is False
    assert "disclaimer" in sig_meta


def test_analyze_auto(client: TestClient, sample_jpeg: Path):
    """Verify POST /api/v1/analyze/auto automatically routes image to image analyzer."""
    with open(sample_jpeg, "rb") as f:
        response = client.post(
            "/api/v1/analyze/auto",
            files={"file": ("auto_detect.jpg", f, "application/octet-stream")}
        )
    assert response.status_code == 200
    report = response.json()
    assert report["file_type"] == "image/jpeg"
    assert "error_level_analysis" in report["forensic_techniques_executed"]


def test_compare_images(client: TestClient, sample_jpeg: Path, sample_cloned_jpeg: Path):
    """Verify POST /api/v1/compare/images calculates SSIM, pHash diff, and histogram correlation."""
    with open(sample_jpeg, "rb") as f1, open(sample_cloned_jpeg, "rb") as f2:
        response = client.post(
            "/api/v1/compare/images",
            files={
                "file1": ("img1.jpg", f1, "image/jpeg"),
                "file2": ("img2.jpg", f2, "image/jpeg")
            }
        )
    assert response.status_code == 200
    comp = response.json()
    assert comp["exact_hash_match"] is False
    assert 0.0 <= comp["structural_similarity_ssim"] <= 1.0
    assert comp["perceptual_hash_difference"] >= 0
    assert -1.0 <= comp["histogram_correlation"] <= 1.0
    assert "visual_similarity_assessment" in comp


def test_compare_documents(client: TestClient, sample_pdf: Path, sample_pdf_with_signature: Path):
    """Verify POST /api/v1/compare/documents compares page counts and text similarity."""
    with open(sample_pdf, "rb") as f1, open(sample_pdf_with_signature, "rb") as f2:
        response = client.post(
            "/api/v1/compare/documents",
            files={
                "doc1": ("doc1.pdf", f1, "application/pdf"),
                "doc2": ("doc2.pdf", f2, "application/pdf")
            }
        )
    assert response.status_code == 200
    res = response.json()
    assert res["exact_hash_match"] is False
    assert res["doc1_page_count"] == 1
    assert res["doc2_page_count"] == 1
    assert 0.0 <= res["text_similarity_ratio"] <= 1.0
