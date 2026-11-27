import pytest
from app.core.ssrf import SSRFValidationError, validate_url_against_ssrf


def test_ssrf_blocks_loopback():
    with pytest.raises(SSRFValidationError):
        validate_url_against_ssrf("http://127.0.0.1:8000/api")

    with pytest.raises(SSRFValidationError):
        validate_url_against_ssrf("http://localhost:8080")


def test_ssrf_blocks_private_ranges():
    # 10.0.0.0/8
    with pytest.raises(SSRFValidationError):
        validate_url_against_ssrf("http://10.0.1.25/admin")

    # 172.16.0.0/12
    with pytest.raises(SSRFValidationError):
        validate_url_against_ssrf("http://172.16.0.1/status")

    # 192.168.0.0/16
    with pytest.raises(SSRFValidationError):
        validate_url_against_ssrf("http://192.168.1.1/")


def test_ssrf_blocks_cloud_metadata():
    with pytest.raises(SSRFValidationError):
        validate_url_against_ssrf("http://169.254.169.254/latest/meta-data/")

    with pytest.raises(SSRFValidationError):
        validate_url_against_ssrf("http://metadata.google.internal/computeMetadata/v1/")


def test_ssrf_blocks_non_http_schemes():
    with pytest.raises(SSRFValidationError):
        validate_url_against_ssrf("file:///etc/passwd")

    with pytest.raises(SSRFValidationError):
        validate_url_against_ssrf("ftp://internal-server/data.tar")

    with pytest.raises(SSRFValidationError):
        validate_url_against_ssrf("gopher://127.0.0.1:70")
