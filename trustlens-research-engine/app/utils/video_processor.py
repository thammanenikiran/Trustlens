import io
from pathlib import Path
from typing import Dict, List, Optional, Union
import cv2
import numpy as np
from PIL import Image

from app.core.config import settings
from app.utils.hashing import compute_sha256_bytes
from app.utils.perceptual_hash import compute_perceptual_hashes


class KeyframeData:
    def __init__(
        self,
        frame_index: int,
        timestamp_seconds: float,
        image_bytes: bytes,
        sha256: str,
        phash: Optional[str] = None
    ):
        self.frame_index = frame_index
        self.timestamp_seconds = timestamp_seconds
        self.image_bytes = image_bytes
        self.sha256 = sha256
        self.phash = phash


def extract_video_keyframes(
    video_path: Union[str, Path],
    max_keyframes: int = settings.MAX_KEYFRAMES_EXTRACTED,
    similarity_threshold: float = settings.KEYFRAME_SIMILARITY_THRESHOLD
) -> List[KeyframeData]:
    """
    Extracts diverse keyframes from a video file using OpenCV.
    - Captures the initial frame and subsequent scene changes.
    - Computes perceptual hash and SHA-256 for each keyframe.
    - Deduplicates visually similar frames based on HSV histogram difference.
    """
    cap = cv2.VideoCapture(str(video_path))
    if not cap.isOpened():
        return []
    
    try:
        fps = cap.get(cv2.CAP_PROP_FPS) or 30.0
        total_frames = int(cap.get(cv2.CAP_PROP_FRAME_COUNT))
        if total_frames <= 0:
            return []
            
        keyframes: List[KeyframeData] = []
        last_hist: Optional[np.ndarray] = None
        
        # Calculate step interval to cover video duration evenly
        sample_step = max(1, int(fps))  # sample roughly 1 frame per second
        
        current_frame = 0
        while cap.isOpened() and len(keyframes) < max_keyframes and current_frame < total_frames:
            cap.set(cv2.CAP_PROP_POS_FRAMES, current_frame)
            ret, frame = cap.read()
            if not ret or frame is None:
                break
                
            # Compute HSV color histogram for scene change detection
            hsv = cv2.cvtColor(frame, cv2.COLOR_BGR2HSV)
            hist = cv2.calcHist([hsv], [0, 1], None, [50, 60], [0, 180, 0, 256])
            cv2.normalize(hist, hist, 0, 1, cv2.NORM_MINMAX)
            
            is_keyframe = False
            if last_hist is None:
                is_keyframe = True
            else:
                sim = cv2.compareHist(last_hist, hist, cv2.HISTCMP_CORREL)
                if sim < similarity_threshold:
                    is_keyframe = True
                    
            if is_keyframe:
                timestamp = round(current_frame / fps, 2)
                # Encode frame to JPEG bytes
                success, buffer = cv2.imencode(".jpg", frame, [cv2.IMWRITE_JPEG_QUALITY, 85])
                if success:
                    frame_bytes = buffer.tobytes()
                    sha256_hash = compute_sha256_bytes(frame_bytes)
                    phash_val, _, _ = compute_perceptual_hashes(frame_bytes)
                    
                    keyframes.append(KeyframeData(
                        frame_index=current_frame,
                        timestamp_seconds=timestamp,
                        image_bytes=frame_bytes,
                        sha256=sha256_hash,
                        phash=phash_val
                    ))
                    last_hist = hist
                    
            current_frame += sample_step
            
        return keyframes
    finally:
        cap.release()
