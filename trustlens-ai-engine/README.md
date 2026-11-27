# TrustLens AI Forensic Engine

**TrustLens – AI-Powered Multimodal Digital Content Authentication and Provenance Verification System**

The TrustLens AI Forensic Engine is a high-performance, CPU-optimized Python FastAPI microservice dedicated to digital forensics, content authentication, and cryptographic provenance verification across images, videos, and documents.

---

## System Overview & Integration Architecture

- **AI Forensic Engine**: FastAPI (Python 3.11), port `8001`
- **Main Backend**: Java 21, Spring Boot, Maven, MySQL, port `8080`
- **Frontend**: Separate web client
- **Communication**: REST API over HTTP with multipart file uploads and structured JSON reports.

```
+------------------+          +--------------------------------------+
|                  |          |        TrustLens AI Engine           |
|  Java 21 Backend |  HTTP    |            (Port 8001)               |
|  (Spring Boot)   | -------->|  - Module 1: Image Forensics         |
|  Port 8080       |          |  - Module 2: Video Forensics         |
|                  | <--------|  - Module 3: Document Forensics      |
|                  |  JSON    |  - Module 4: Provenance Verification |
+------------------+  Report  |  - Module 5: Report Synthesis        |
                              +--------------------------------------+
```

---

## Project Structure

```
trustlens-ai-engine/
├── app/
│   ├── main.py                  # FastAPI application entry point & CORS
│   ├── api/
│   │   ├── __init__.py
│   │   ├── routes_health.py     # GET /health, GET /api/v1/capabilities
│   │   ├── routes_analyze.py    # POST /api/v1/analyze/{image,video,document,auto}
│   │   └── routes_verify.py     # POST /api/v1/verify/hash, POST /api/v1/compare/{images,documents}
│   ├── core/
│   │   ├── __init__.py
│   │   ├── config.py            # Pydantic Settings & environment variables
│   │   ├── security.py          # Internal token verification, filename sanitization
│   │   ├── logging.py           # Structured safe logging (zero content leaks)
│   │   └── exceptions.py        # Custom forensic exceptions & HTTP handlers
│   ├── schemas/
│   │   ├── __init__.py
│   │   ├── common.py            # Enums, FindingItem, EvidenceReference, Responses
│   │   └── forensic_report.py   # Full ForensicReport schema
│   ├── analyzers/
│   │   ├── __init__.py
│   │   ├── base.py              # BaseAnalyzer protocol & AnalysisResult
│   │   ├── image_analyzer.py    # ELA, noise inconsistency, copy-move, EXIF, pHash
│   │   ├── video_analyzer.py    # OpenCV sampling, scene cuts, duplicate detection
│   │   └── document_analyzer.py # PyMuPDF parsing, structure, fonts, signature detection
│   ├── services/
│   │   ├── __init__.py
│   │   ├── hash_service.py      # Streamed SHA-256 & pairwise media comparison
│   │   ├── report_generator.py  # Report assembly & objective forensic verdict synthesis
│   │   └── orchestrator.py      # Analyzer dispatch, auto routing & capability inspection
│   └── utils/
│       ├── __init__.py
│       ├── file_utils.py        # Magic byte detection, streaming SHA-256, secure tempfiles
│       └── imaging_utils.py     # ELA computation, Laplacian noise map, ORB clustering
├── models/
│   ├── .gitkeep
│   └── README.md                # Authentic model weight placement policy
├── tests/
│   ├── __init__.py
│   ├── conftest.py              # Real media generator fixtures (JPEG, MP4, PDF)
│   └── test_forensics.py        # Automated test suite (11 test cases)
├── .env.example
├── .env
├── .gitignore
├── requirements.txt
└── README.md
```

---

## Quickstart & Server Execution

### 1. Environment Requirements
- Python 3.11 (64-bit) installed.
- Python virtual environment configured at `.venv`.

### 2. Startup Command

Run from the `trustlens-ai-engine` workspace root:

```powershell
# Windows PowerShell (Direct venv invocation)
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8001

# Or with activated venv
.\.venv\Scripts\Activate.ps1
uvicorn app.main:app --host 127.0.0.1 --port 8001
```

### 3. API Documentation & Swagger UI
- Interactive Swagger UI: **http://127.0.0.1:8001/docs**
- ReDoc Documentation: **http://127.0.0.1:8001/redoc**
- OpenAPI Schema JSON: **http://127.0.0.1:8001/openapi.json**

---

## Forensic Modules Implemented

### Module 1: Image Forensic Analysis
- **File Signature & Magic Byte Validation**: Rejects renamed or disguised file extensions using raw binary inspection (`FF D8 FF`, `89 50 4E 47`, etc.).
- **EXIF Metadata Extraction**: Identifies camera manufacturer, device model, capture timestamps, GPS coordinates, and flags tags associated with digital editing tools (Adobe Photoshop, GIMP, Canva, PicsArt).
- **Dimensions & Compression Analysis**: Pixel dimensions, aspect ratio, color mode, and JPEG quantization table inspection.
- **Error Level Analysis (ELA)**: Resaves image at Q92 to compute differential compression decay; calculates mean error, max error, and standard deviation to detect spliced regions.
- **Noise Inconsistency Analysis**: Applies high-pass Laplacian filtering across spatial 32x32 tiles, computing coefficient of variation to spot splicing from disparate sensors.
- **Copy-Move Manipulation Detection**: ORB keypoint descriptor matching with spatial Euclidean distance filtering and translation vector clustering to detect cloned objects.
- **Perceptual Hashing**: Computes `pHash`, `aHash`, `dHash`, and `wHash` (wavelet hash).
- **Evidence Visualization**: Generates base64-encoded PNG visual artifacts (`ELA_MASK`, `NOISE_MAP`, `KEYPOINT_MATCH`).

### Module 2: Video Forensic Analysis
- **Container Metadata Extraction**: Duration, resolution, frame rate, total frames, and FourCC codec using OpenCV video capture.
- **Configurable Frame Sampling**: Uniform temporal sampling across video stream up to configured limit (`MAX_VIDEO_SAMPLE_FRAMES = 120`).
- **Duplicate & Frozen Frame Detection**: Identifies repeated or frozen frame sequences indicating dropped frames or looping tampering.
- **Temporal Consistency & Scene Transitions**: Evaluates frame-to-frame color histogram correlation (`cv2.HISTCMP_CORREL`) and pixel variance to detect abrupt scene transitions and temporal jitter.
- **Timestamped Evidence Reporting**: All transitions and keyframe previews are timestamped in standard `HH:MM:SS.mmm` format.

### Module 3: Document Forensic Analysis
- **PDF Metadata & Date Discrepancy**: PyMuPDF extraction of title, author, producer, creator, creation date, and modification date (flags revision gaps).
- **Structural Integrity**: Evaluates raw PDF byte structure, counts incremental revisions (`%%EOF` markers), detects embedded JavaScript or launch actions.
- **Font & Layout Consistency**: Scans page font inventories, detecting anomalous font switching (>6 fonts per page) indicative of text splicing.
- **Embedded Image Extraction**: Extracts embedded raster graphics and calculates perceptual hashes for embedded figures.
- **Page Rendering**: Renders first page at 120 DPI as a base64 visual audit artifact.
- **Digital Signature Presence Detection**: Identifies `/Type /Sig` and `/ByteRange` dictionary structures. **Strict Disclaimers Applied**: Clearly states that presence of signature dictionaries does not constitute validated PKI trust chain verification.
- **Tesseract OCR Graceful Fallback**: Attempts OCR when scanned pages lack digital text; if Tesseract is not installed on the host, reports capability as unavailable and proceeds without interruption.

### Module 4: Integrity and Provenance Verification
- **Chunked SHA-256 Hashing**: Streams 64KB chunks to ensure memory efficiency on large media files.
- **Trusted Reference Comparison**: Compares against client-supplied reference hash, classifying results into `VERIFIED_EXACT_MATCH`, `HASH_MISMATCH`, or `UNVERIFIED_NO_REFERENCE`.
- **Core Forensic Principle**: Missing reference hashes do **not** classify a file as fraudulent.

### Module 5: Structured Forensic Report
Every analysis endpoint returns a standardized `ForensicReport` JSON object:
- `analysis_id` (UUID)
- `asset_id` (Optional external reference from Spring Boot)
- `file_name`, `file_type`, `file_size_bytes`, `sha256_hash`, `analysis_timestamp`
- `extracted_metadata`
- `forensic_techniques_executed`
- `individual_findings` (with objective metrics, e.g. `pHash distance`, `ELA variance`, never random scores)
- `evidence_references` (base64 visual maps, keyframes)
- `reference_integrity_result`
- `analysis_limitations`
- `unavailable_capabilities`
- `processing_duration_ms`
- `overall_assessment` (`verdict`, `summary`, `caveats`)

---

## API Request / Response Contracts for Spring Boot Integration

### 1. `POST /api/v1/analyze/image`
**Request**: `multipart/form-data`
- `file` (File, Required): Image binary (JPEG, PNG, WEBP, etc.)
- `asset_id` (String, Optional): External ID from MySQL database
- `reference_hash` (String, Optional): 64-character SHA-256 reference hash

**Response** (`200 OK`):
```json
{
  "analysis_id": "b3e390c9-9eb1-4d39-95a6-42d6211832f0",
  "asset_id": "ASSET-IMG-101",
  "file_name": "sample_authentic.jpg",
  "file_type": "image/jpeg",
  "file_size_bytes": 14210,
  "sha256_hash": "a4b12...",
  "analysis_timestamp": "2026-11-26T17:37:12.123456+00:00",
  "extracted_metadata": {
    "dimensions": { "width": 320, "height": 240, "aspect_ratio": 1.333 },
    "color_mode": "RGB",
    "exif": {},
    "ela_metrics": { "mean_error": 0.0, "max_error": 0.0, "std_error": 0.0 },
    "noise_metrics": { "variance_mean": 12.3, "coefficient_of_variation": 0.42 },
    "perceptual_hashes": {
      "p_hash": "8000000000000000",
      "d_hash": "0000000000000000"
    }
  },
  "forensic_techniques_executed": [
    "file_signature_validation",
    "dimensions_compression_analysis",
    "exif_metadata_analysis",
    "error_level_analysis",
    "noise_inconsistency_analysis",
    "copy_move_detection",
    "perceptual_hashing"
  ],
  "individual_findings": [
    {
      "technique": "file_signature_validation",
      "status": "NORMAL",
      "details": "Binary file header matches genuine format specification for image/jpeg.",
      "confidence_metric": { "magic_bytes_verified": true }
    }
  ],
  "evidence_references": [
    {
      "type": "ELA_MASK",
      "description": "Error Level Analysis visual artifact map (JPEG resave difference at Q92)",
      "data": "data:image/png;base64,iVBORw0KGgo..."
    }
  ],
  "reference_integrity_result": {
    "reference_hash_provided": "a4b12...",
    "computed_hash": "a4b12...",
    "matches_reference": true,
    "provenance_status": "VERIFIED_EXACT_MATCH",
    "provenance_note": "Cryptographic integrity verified against supplied trusted reference hash."
  },
  "analysis_limitations": [
    "EXIF metadata is absent; camera provenance cannot be established from file tags."
  ],
  "unavailable_capabilities": [
    "deepfake_ai_model (model weights not installed in models/ directory)"
  ],
  "processing_duration_ms": 38.45,
  "overall_assessment": {
    "verdict": "AUTHENTIC_MATCH",
    "summary": "File matches trusted reference hash bit-for-bit. All executed multimodal forensic checks confirmed structural, noise, and compression consistency.",
    "caveats": [
      "Forensic heuristic signals represent probabilistic indicators and must not be interpreted as absolute legal proof.",
      "Cryptographic SHA-256 hash verification confirms bit-level byte consistency; it does not attest to real-world factual truthfulness."
    ]
  }
}
```

### 2. `POST /api/v1/analyze/video`
**Request**: `multipart/form-data`
- `file` (File, Required): MP4, AVI, MKV, WEBM video stream
- `asset_id` (String, Optional)
- `reference_hash` (String, Optional)

### 3. `POST /api/v1/analyze/document`
**Request**: `multipart/form-data`
- `file` (File, Required): PDF, PNG, JPG document
- `asset_id` (String, Optional)
- `reference_hash` (String, Optional)

### 4. `POST /api/v1/analyze/auto`
**Request**: `multipart/form-data`
- `file` (File, Required): Media file of any supported format. Automatically identifies format via binary magic bytes and routes to image, video, or document analyzer.

### 5. `POST /api/v1/verify/hash`
**Request**: `multipart/form-data`
- `file` (File, Required)
- `reference_hash` (String, Optional)

**Response**:
```json
{
  "computed_sha256": "5d41402abc4b2a76b9719d911017c592...",
  "file_size_bytes": 1048576,
  "detected_mime_type": "image/jpeg",
  "reference_hash": "5d41402abc4b2a76b9719d911017c592...",
  "is_match": true,
  "provenance_status": "VERIFIED_EXACT_MATCH",
  "message": "Computed SHA-256 exactly matches trusted reference hash. Bit-level integrity verified."
}
```

### 6. `POST /api/v1/compare/images`
**Request**: `multipart/form-data` (`file1`, `file2`)
**Response**:
```json
{
  "file1_sha256": "...",
  "file2_sha256": "...",
  "exact_hash_match": false,
  "dimensions_match": true,
  "file1_dimensions": [800, 600],
  "file2_dimensions": [800, 600],
  "structural_similarity_ssim": 0.9654,
  "perceptual_hash_difference": 2,
  "histogram_correlation": 0.9912,
  "visual_similarity_assessment": "Visually identical content with minor re-encoding or metadata differences.",
  "processing_duration_ms": 62.15
}
```

### 7. `POST /api/v1/compare/documents`
**Request**: `multipart/form-data` (`doc1`, `doc2`)
**Response**:
```json
{
  "doc1_sha256": "...",
  "doc2_sha256": "...",
  "exact_hash_match": false,
  "doc1_page_count": 3,
  "doc2_page_count": 3,
  "text_exact_match": false,
  "text_similarity_ratio": 0.942,
  "jaccard_token_similarity": 0.915,
  "structural_differences": [],
  "processing_duration_ms": 45.2
}
```

---

## Spring Boot Integration Example (Java 21)

```java
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

public class TrustLensAiClient {

    private final RestClient restClient;

    public TrustLensAiClient(String aiEngineBaseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(aiEngineBaseUrl) // e.g. "http://127.0.0.1:8001"
                .build();
    }

    public String analyzeAsset(String assetId, java.io.File file, String expectedHash) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new FileSystemResource(file));
        if (assetId != null) body.add("asset_id", assetId);
        if (expectedHash != null) body.add("reference_hash", expectedHash);

        return restClient.post()
                .uri("/api/v1/analyze/auto")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body)
                .retrieve()
                .body(String.class);
    }
}
```

---

## Automated Test Verification

Execute all unit and integration tests with pytest:

```powershell
.\.venv\Scripts\python.exe -m pytest -v
```

Test Results:
- `tests/test_forensics.py::test_health_endpoint` **PASSED**
- `tests/test_forensics.py::test_capabilities_endpoint` **PASSED**
- `tests/test_forensics.py::test_verify_hash_exact_match` **PASSED**
- `tests/test_forensics.py::test_verify_hash_mismatch` **PASSED**
- `tests/test_forensics.py::test_analyze_image_authentic` **PASSED**
- `tests/test_forensics.py::test_analyze_video` **PASSED**
- `tests/test_forensics.py::test_analyze_document_pdf` **PASSED**
- `tests/test_forensics.py::test_analyze_document_with_signature_markers` **PASSED**
- `tests/test_forensics.py::test_analyze_auto` **PASSED**
- `tests/test_forensics.py::test_compare_images` **PASSED**
- `tests/test_forensics.py::test_compare_documents` **PASSED**

**Status: 11 passed in 2.69s**

---

## System Limitations & Boundaries

1. **Host Binary Dependencies**:
   - External FFmpeg CLI is optional; if absent from system PATH, OpenCV is utilized for video stream decoding.
   - Tesseract OCR is optional; if not installed on the host, digital text extraction and structural analysis proceed normally with optical character recognition gracefully reported as unavailable.
2. **AI Model Weights**:
   - In adherence to forensic integrity policies, no fabricated deepfake models or random confidence scores are used. Deepfake neural network capabilities activate only when real model weights are placed inside the `models/` directory.
3. **Cryptographic PKI Validation**:
   - Detection of `/Type /Sig` and `/ByteRange` in PDF files identifies digital signature dictionary presence; complete cryptographic trust chain validation requires an authoritative PKI root certificate store.
