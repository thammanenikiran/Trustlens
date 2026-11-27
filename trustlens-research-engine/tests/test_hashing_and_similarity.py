import io
from PIL import Image
from app.utils.domain_analyzer import analyze_domain_authority, extract_domain
from app.utils.hashing import compute_sha256_bytes
from app.utils.perceptual_hash import compare_perceptual_hashes, compute_perceptual_hashes
from app.utils.text_matcher import calculate_text_similarity


def test_sha256_bytes():
    data = b"TrustLens Forensic Authentication Test"
    hash1 = compute_sha256_bytes(data)
    hash2 = compute_sha256_bytes(data)
    assert hash1 == hash2
    assert len(hash1) == 64


def test_perceptual_hashing():
    # Create two synthetic images: identical vs different
    img1 = Image.new("RGB", (100, 100), color=(255, 0, 0))
    img2 = Image.new("RGB", (100, 100), color=(255, 0, 0))
    img3 = Image.new("RGB", (100, 100), color=(0, 255, 0))

    phash1, _, _ = compute_perceptual_hashes(img1)
    phash2, _, _ = compute_perceptual_hashes(img2)
    phash3, _, _ = compute_perceptual_hashes(img3)

    assert phash1 is not None
    assert phash1 == phash2

    sim_identical = compare_perceptual_hashes(phash1, phash2)
    assert sim_identical == 1.0


def test_text_similarity():
    text1 = "University of Delhi Degree Certificate 2023"
    text2 = "Degree Certificate 2023 University of Delhi"
    text3 = "Unrelated Commercial Purchase Invoice"

    sim_same = calculate_text_similarity(text1, text2)
    assert sim_same["token_sort_ratio"] == 1.0  # Word order invariant
    assert sim_same["composite_score"] >= 0.85

    sim_diff = calculate_text_similarity(text1, text3)
    assert sim_diff["composite_score"] < 0.50


def test_domain_authority_analysis():
    # Government domains
    is_off, cat = analyze_domain_authority("https://pib.gov.in/PressReleasePage.aspx")
    assert is_off is True
    assert "Government" in cat

    is_off, cat = analyze_domain_authority("https://www.education.gov.in/en")
    assert is_off is True

    # Academic domains
    is_off, cat = analyze_domain_authority("https://www.iitd.ac.in/academics")
    assert is_off is True
    assert "Academic" in cat

    # Wire agencies
    is_off, cat = analyze_domain_authority("https://www.reuters.com/world/india")
    assert is_off is True
    assert "News Agency" in cat

    # Public web source
    is_off, cat = analyze_domain_authority("https://random-blog.xyz/post/123")
    assert is_off is False
