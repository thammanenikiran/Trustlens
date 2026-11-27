import pytest
from httpx import ASGITransport, AsyncClient
from app.main import app


@pytest.mark.asyncio
async def test_health_endpoint():
    transport = ASGITransport(app=app)
    async with AsyncClient(transport=transport, base_url="http://test") as client:
        response = await client.get("/health")
        assert response.status_code == 200
        data = response.json()
        assert data["status"] == "ok"
        assert data["service"] == "trustlens-research-engine"
        assert "providers" in data
        assert "brave_search" in data["providers"]
        assert "google_cloud_vision" in data["providers"]


@pytest.mark.asyncio
async def test_capabilities_endpoint():
    transport = ASGITransport(app=app)
    async with AsyncClient(transport=transport, base_url="http://test") as client:
        response = await client.get("/api/v1/capabilities")
        assert response.status_code == 200
        data = response.json()
        assert data["service"] == "trustlens-research-engine"
        assert "providers" in data
        assert "brave_search" in data["providers"]
        assert "google_cloud_vision" in data["providers"]
        assert "supported_media_types" in data
        assert "image" in data["supported_media_types"]
        assert "video" in data["supported_media_types"]
        assert "document" in data["supported_media_types"]
        assert "security_features" in data
        assert len(data["security_features"]) > 0
