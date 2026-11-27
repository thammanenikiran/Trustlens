import io
import tempfile
from pathlib import Path
import cv2
import numpy as np
import pytest
from httpx import ASGITransport, AsyncClient
from app.main import app
from app.utils.video_processor import extract_video_keyframes


def create_synthetic_test_video(file_path: Path):
    """Creates a 2-second 30fps synthetic video with two contrasting color scenes."""
    fourcc = cv2.VideoWriter_fourcc(*'mp4v')
    out = cv2.VideoWriter(str(file_path), fourcc, 30.0, (64, 64))
    
    # Scene 1: Blue frames (1 second, 30 frames)
    blue_frame = np.zeros((64, 64, 3), dtype=np.uint8)
    blue_frame[:] = (255, 0, 0)
    for _ in range(30):
        out.write(blue_frame)
        
    # Scene 2: Yellow frames (1 second, 30 frames)
    yellow_frame = np.zeros((64, 64, 3), dtype=np.uint8)
    yellow_frame[:] = (0, 255, 255)
    for _ in range(30):
        out.write(yellow_frame)
        
    out.release()


def test_video_keyframe_extraction():
    with tempfile.NamedTemporaryFile(suffix=".mp4", delete=False) as f:
        temp_path = Path(f.name)
        
    try:
        create_synthetic_test_video(temp_path)
        keyframes = extract_video_keyframes(temp_path, max_keyframes=3)
        assert len(keyframes) >= 1
        assert keyframes[0].sha256 is not None
        assert keyframes[0].timestamp_seconds >= 0.0
    finally:
        if temp_path.exists():
            temp_path.unlink()


@pytest.mark.asyncio
async def test_video_research_endpoint():
    with tempfile.NamedTemporaryFile(suffix=".mp4", delete=False) as f:
        temp_path = Path(f.name)
        
    try:
        create_synthetic_test_video(temp_path)
        video_bytes = temp_path.read_bytes()
        
        transport = ASGITransport(app=app)
        async with AsyncClient(transport=transport, base_url="http://test") as client:
            files = {"file": ("test_video.mp4", video_bytes, "video/mp4")}
            data = {"title": "Test Synthetic Video Broadcast", "asset_id": "vid_asset_999"}
            response = await client.post("/api/v1/research/video", files=files, data=data)
            assert response.status_code == 200
            res = response.json()
            assert res["research_type"] == "video"
            assert res["asset_id"] == "vid_asset_999"
            assert len(res["reference_matches"]) >= 1
            assert "keyframe_timestamp" in res["reference_matches"][0]["match_type"]
            assert any("Video keyframe research" in lim for lim in res["research_limitations"])
    finally:
        if temp_path.exists():
            temp_path.unlink()
