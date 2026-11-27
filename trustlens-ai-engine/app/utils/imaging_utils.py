"""Imaging forensics utilities: ELA, Noise inconsistency, Copy-Move detection, Perceptual Hashing."""
import io
import base64
import numpy as np
from PIL import Image, ImageChops, ImageEnhance
import cv2
import imagehash
from typing import Dict, Any, Tuple, List, Optional
from app.core.exceptions import ResourceLimitExceededError
from app.core.config import settings


def validate_image_dimensions(img: Image.Image) -> Tuple[int, int]:
    """Validate that image dimensions do not exceed safe server boundaries."""
    width, height = img.size
    if width > settings.MAX_IMAGE_DIMENSION or height > settings.MAX_IMAGE_DIMENSION:
        raise ResourceLimitExceededError(
            f"Image dimensions ({width}x{height}) exceed maximum allowed limit of {settings.MAX_IMAGE_DIMENSION}px."
        )
    return width, height


def compute_perceptual_hashes(img: Image.Image) -> Dict[str, str]:
    """Calculate multiple perceptual hashes (pHash, aHash, dHash, wHash)."""
    return {
        "p_hash": str(imagehash.phash(img)),
        "a_hash": str(imagehash.average_hash(img)),
        "d_hash": str(imagehash.dhash(img)),
        "w_hash": str(imagehash.whash(img)),
    }


def compute_ela(
    image: Image.Image,
    quality: int = 90,
    scale_multiplier: float = 15.0
) -> Tuple[Image.Image, float, float, float]:
    """Perform Error Level Analysis (ELA).
    Resaves image at a standard JPEG quality level to identify compression level inconsistencies.
    Returns: (ela_pil_image, mean_error, max_error, error_std_dev)
    """
    # Convert image to RGB if not already
    orig = image.convert("RGB")

    # Resave to in-memory buffer at specified quality
    buffer = io.BytesIO()
    orig.save(buffer, format="JPEG", quality=quality)
    buffer.seek(0)
    resaved = Image.open(buffer)

    # Calculate absolute difference
    diff = ImageChops.difference(orig, resaved)
    
    # Calculate objective metrics before scaling
    diff_arr = np.array(diff, dtype=np.float32)
    mean_error = float(np.mean(diff_arr))
    max_error = float(np.max(diff_arr))
    std_error = float(np.std(diff_arr))

    # Scale difference for human visual inspection
    enhanced = ImageEnhance.Brightness(diff).enhance(scale_multiplier)
    return enhanced, mean_error, max_error, std_error


def compute_noise_inconsistency(
    image: Image.Image,
    tile_size: int = 32
) -> Tuple[Optional[Image.Image], Dict[str, Any]]:
    """Analyze high-frequency noise variance across spatial tiles.
    Spliced or inserted regions from different cameras/sources often exhibit differing sensor noise levels.
    """
    img_gray = np.array(image.convert("L"), dtype=np.float32)
    h, w = img_gray.shape

    if h < tile_size or w < tile_size:
        return None, {
            "tiles_analyzed": 0,
            "variance_mean": 0.0,
            "variance_std": 0.0,
            "coefficient_of_variation": 0.0,
            "anomalous_tile_count": 0,
            "assessment": "Image too small for tile-based noise analysis"
        }

    # High-pass filter via Laplacian operator
    laplacian = cv2.Laplacian(img_gray, cv2.CV_32F)

    # Tile-wise variance calculation
    n_tiles_y = h // tile_size
    n_tiles_x = w // tile_size
    variances = []
    tile_map = np.zeros((n_tiles_y, n_tiles_x), dtype=np.float32)

    for i in range(n_tiles_y):
        for j in range(n_tiles_x):
            tile = laplacian[i*tile_size:(i+1)*tile_size, j*tile_size:(j+1)*tile_size]
            var = float(np.var(tile))
            variances.append(var)
            tile_map[i, j] = var

    variances_arr = np.array(variances)
    mean_var = float(np.mean(variances_arr))
    std_var = float(np.std(variances_arr))
    cov = float(std_var / (mean_var + 1e-6))

    # Identify tiles deviating by more than 2.5 standard deviations
    outlier_threshold = mean_var + 2.5 * std_var
    anomalous_tiles = int(np.sum(variances_arr > outlier_threshold))

    # Generate normalized heatmap
    norm_map = cv2.normalize(tile_map, None, 0, 255, cv2.NORM_MINMAX)
    heatmap = cv2.applyColorMap(norm_map.astype(np.uint8), cv2.COLORMAP_JET)
    heatmap_pil = Image.fromarray(cv2.cvtColor(heatmap, cv2.COLOR_BGR2RGB))

    return heatmap_pil, {
        "tiles_analyzed": int(n_tiles_x * n_tiles_y),
        "tile_size": tile_size,
        "variance_mean": round(mean_var, 3),
        "variance_std": round(std_var, 3),
        "coefficient_of_variation": round(cov, 4),
        "anomalous_tile_count": anomalous_tiles,
        "anomalous_tile_ratio": round(anomalous_tiles / len(variances), 4) if len(variances) > 0 else 0.0
    }


def detect_copy_move_keypoints(
    image: Image.Image,
    min_euclidean_distance: float = 35.0,
    ratio_threshold: float = 0.72
) -> Tuple[Optional[Image.Image], Dict[str, Any]]:
    """Detect copy-move cloning manipulations using ORB keypoint matching and spatial clustering.
    Cloned regions have identical or near-identical feature descriptors at distant spatial coordinates.
    """
    img_cv = cv2.cvtColor(np.array(image.convert("RGB")), cv2.COLOR_RGB2BGR)
    gray = cv2.cvtColor(img_cv, cv2.COLOR_BGR2GRAY)

    orb = cv2.ORB_create(nfeatures=1500, fastThreshold=12)
    keypoints, descriptors = orb.detectAndCompute(gray, None)

    if descriptors is None or len(descriptors) < 10:
        return None, {
            "keypoints_detected": 0 if keypoints is None else len(keypoints),
            "matched_pairs": 0,
            "clustered_clone_vectors": 0,
            "copy_move_indicated": False,
            "details": "Insufficient textural keypoints for copy-move feature matching."
        }

    # Match descriptors using BFMatcher with Hamming norm
    bf = cv2.BFMatcher(cv2.NORM_HAMMING, crossCheck=False)
    # k=3 to get best non-identical matches
    raw_matches = bf.knnMatch(descriptors, descriptors, k=3)

    valid_matches: List[Tuple[cv2.KeyPoint, cv2.KeyPoint, float, float]] = []
    displacement_vectors = []

    for m in raw_matches:
        # First match is always self-match (dist 0), check second and third
        if len(m) >= 2:
            candidate = m[1]
            if candidate.queryIdx != candidate.trainIdx:
                pt1 = keypoints[candidate.queryIdx].pt
                pt2 = keypoints[candidate.trainIdx].pt
                # Calculate physical spatial distance between keypoints
                spatial_dist = np.hypot(pt1[0] - pt2[0], pt1[1] - pt2[1])
                
                # Exclude near-neighbors (natural repetitive texture)
                if spatial_dist >= min_euclidean_distance and candidate.distance < 45:
                    dx = pt1[0] - pt2[0]
                    dy = pt1[1] - pt2[1]
                    valid_matches.append((keypoints[candidate.queryIdx], keypoints[candidate.trainIdx], spatial_dist, candidate.distance))
                    displacement_vectors.append((round(dx / 10) * 10, round(dy / 10) * 10))

    # Cluster displacement vectors to find coherent translation shifts
    from collections import Counter
    vector_counts = Counter(displacement_vectors)
    max_cluster_size = max(vector_counts.values()) if vector_counts else 0

    # Draw evidence lines if significant clone pairs found
    viz_img = None
    if len(valid_matches) > 0:
        canvas = img_cv.copy()
        for kp1, kp2, s_dist, d_dist in valid_matches[:50]:
            p1 = (int(kp1.pt[0]), int(kp1.pt[1]))
            p2 = (int(kp2.pt[0]), int(kp2.pt[1]))
            cv2.circle(canvas, p1, 4, (0, 0, 255), -1)
            cv2.circle(canvas, p2, 4, (0, 255, 0), -1)
            cv2.line(canvas, p1, p2, (255, 255, 0), 1)
        viz_pil = Image.fromarray(cv2.cvtColor(canvas, cv2.COLOR_BGR2RGB))
        viz_img = viz_pil

    is_suspicious = max_cluster_size >= 6 or len(valid_matches) > 30

    return viz_img, {
        "keypoints_detected": len(keypoints),
        "valid_distant_matches": len(valid_matches),
        "max_vector_cluster_size": max_cluster_size,
        "copy_move_indicated": is_suspicious,
        "details": (
            f"Found {len(valid_matches)} distant matching keypoint pairs. "
            f"Maximum parallel displacement cluster: {max_cluster_size} pairs."
            if is_suspicious else
            f"No coherent copy-move translation clusters detected across {len(keypoints)} keypoints."
        )
    }


def pil_to_base64_png(image: Image.Image, max_dim: int = 800) -> str:
    """Resize for preview efficiency and return base64 data URI."""
    preview = image.copy()
    preview.thumbnail((max_dim, max_dim), Image.Resampling.LANCZOS)
    buffer = io.BytesIO()
    preview.save(buffer, format="PNG", optimize=True)
    b64_str = base64.b64encode(buffer.getvalue()).decode("ascii")
    return f"data:image/png;base64,{b64_str}"
