import io
import pytest
from PIL import Image
from pypdf import PdfWriter
from httpx import ASGITransport, AsyncClient
from app.main import app


def create_test_image_bytes() -> bytes:
    img = Image.new("RGB", (64, 64), color=(73, 109, 137))
    buf = io.BytesIO()
    img.save(buf, format="PNG")
    return buf.getvalue()


def create_test_pdf_bytes(text: str = "TrustLens Test Document") -> bytes:
    writer = PdfWriter()
    writer.add_blank_page(width=200, height=200)
    # Add document info
    writer.add_metadata({
        "/Title": "TrustLens Academic Reference Specification",
        "/Author": "TrustLens Research Group"
    })
    buf = io.BytesIO()
    writer.write(buf)
    return buf.getvalue()


@pytest.mark.asyncio
async def test_text_research_endpoint():
    transport = ASGITransport(app=app)
    async with AsyncClient(transport=transport, base_url="http://test") as client:
        payload = {
            "text": "Press Information Bureau Government of India authentic release",
            "title": "Government Press Release",
            "asset_id": "asset_text_123"
        }
        response = await client.post("/api/v1/research/text", json=payload)
        assert response.status_code == 200
        data = response.json()
        assert data["research_type"] == "text"
        assert data["asset_id"] == "asset_text_123"
        assert "overall_assessment" in data
        assert "research_limitations" in data
        # Check providers report missing credentials cleanly when key is not set
        assert "brave_search" in data["provider_availability"]


@pytest.mark.asyncio
async def test_compare_reference_text_json():
    transport = ASGITransport(app=app)
    async with AsyncClient(transport=transport, base_url="http://test") as client:
        payload = {
            "candidate_text": "Digital Provenance Verification System v1.0",
            "reference_text": "Digital Provenance Verification System v1.0",
            "asset_id": "asset_comp_001"
        }
        response = await client.post("/api/v1/research/compare-reference", json=payload)
        assert response.status_code == 200
        data = response.json()
        assert data["exact_hash_match"] is True
        assert len(data["similarity_measurements"]) > 0


@pytest.mark.asyncio
async def test_image_research_endpoint():
    transport = ASGITransport(app=app)
    async with AsyncClient(transport=transport, base_url="http://test") as client:
        img_bytes = create_test_image_bytes()
        files = {
            "file": ("test_image.png", img_bytes, "image/png"),
            "reference_file": ("ref_image.png", img_bytes, "image/png")
        }
        data = {
            "asset_id": "img_asset_456",
            "title": "Test Image"
        }
        response = await client.post("/api/v1/research/image", files=files, data=data)
        assert response.status_code == 200
        res = response.json()
        assert res["research_type"] == "image"
        assert res["asset_id"] == "img_asset_456"
        assert res["overall_assessment"]["status"] == "corroborated"
        # Verify limitation stating earliest discovered image is not necessarily original
        assert any("earliest discovered" in lim for lim in res["research_limitations"])


@pytest.mark.asyncio
async def test_document_research_endpoint():
    transport = ASGITransport(app=app)
    async with AsyncClient(transport=transport, base_url="http://test") as client:
        pdf_bytes = create_test_pdf_bytes()
        files = {
            "file": ("candidate_doc.pdf", pdf_bytes, "application/pdf"),
            "reference_file": ("reference_doc.pdf", pdf_bytes, "application/pdf")
        }
        data = {
            "asset_id": "doc_asset_789",
            "title": "Academic Degree",
            "consent_to_external_search": "false"
        }
        response = await client.post("/api/v1/research/document", files=files, data=data)
        assert response.status_code == 200
        res = response.json()
        assert res["research_type"] == "document"
        assert res["overall_assessment"]["status"] == "corroborated"
        # Check limitation mentions that direct institutional DBs (DigiLocker, NAD) require authorized integrations
        assert any("DigiLocker" in lim for lim in res["research_limitations"])


@pytest.mark.asyncio
async def test_auto_research_endpoint():
    transport = ASGITransport(app=app)
    async with AsyncClient(transport=transport, base_url="http://test") as client:
        # 1. Auto research with JSON text
        payload = {"text": "Autonomous multimodal verification engine test query"}
        response = await client.post("/api/v1/research/auto", json=payload)
        assert response.status_code == 200
        assert response.json()["research_type"] == "text"

        # 2. Auto research with image file
        img_bytes = create_test_image_bytes()
        files = {"file": ("sample.png", img_bytes, "image/png")}
        response = await client.post("/api/v1/research/auto", files=files)
        assert response.status_code == 200
        assert response.json()["research_type"] == "image"
