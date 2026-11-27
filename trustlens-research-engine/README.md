# TrustLens — Intelligent Research and Provenance Verification Engine (Phase 4)

[![FastAPI](https://img.shields.io/badge/FastAPI-0.110+-009688.svg?logo=fastapi)](https://fastapi.tiangolo.com)
[![Python](https://img.shields.io/badge/Python-3.11+-3776AB.svg?logo=python)](https://python.org)
[![Port](https://img.shields.io/badge/Service%20Port-8002-blue.svg)]()
[![License](https://img.shields.io/badge/License-Proprietary-red.svg)]()

The **TrustLens Research and Provenance Verification Engine** is a high-performance microservice (Port `8002`) built for multimodal digital content authentication, reverse provenance discovery, and comparative evidence evaluation. It operates alongside the Spring Boot backend (Port `8080`) and the Python AI Forensic Engine (Port `8001`).

---

## Architectural Principles & Strict Guarantees

1. **Zero Mock Results / Zero Fabricated References**: When external search engines (Brave Search) or cloud vision services (Google Cloud Vision) lack credentials, the engine explicitly reports `missing_credentials` and operates in local comparative verification mode. It never manufactures fake search entries or fictitious citations.
2. **No Arbitrary Confidence Percentages**: Evidentiary assessments are qualitative and evidence-backed (e.g., `corroborated`, `disputed`, `insufficient_evidence`, `inconclusive`).
3. **Earliest Discovery Principle**: Discovered web image timestamps are indexed dates, not proof of authorship. The engine explicitly notes that the earliest discovered public image is not necessarily the original.
4. **Confidentiality & PII Protection**: Documents are scanned for sensitive identifiers (Aadhaar, PAN, Passport, Credit Cards). Documents containing PII are suppressed from external web queries unless explicit consent is provided. Direct institutional verifications (DigiLocker, NAD) are documented as requiring authorized integrations.
5. **SSRF Hardening**: External image or reference fetches are protected against Server-Side Request Forgery (SSRF). Loopback, private IP ranges (10.0.0.0/8, 172.16.0.0/12, 192.168.0.0/16), link-local, multicast, cloud metadata IPs, and non-HTTP schemes are strictly prohibited and validated on every redirect hop.

---

## Modules

- **Module 1: Intelligent Web Research**: Generates 1-3 targeted queries from claims/titles, queries Brave Search API, extracts publication metadata, eliminates duplicates, and ranks evidence by token overlap and domain authority.
- **Module 2: Reverse Image Research**: Optional Google Cloud Vision Web Detection integration, exact SHA-256 and Perceptual Hash (pHash, dHash, aHash) similarity comparison against reference images.
- **Module 3: Video Provenance Research**: Scene change keyframe extraction via OpenCV, timestamp indexing, SHA-256 and pHash fingerprinting, and related published video discovery.
- **Module 4: Document Verification Research**: PDF text and metadata extraction via `pypdf`, PII detection guardrails, RapidFuzz text similarity (token sort ratio, Levenshtein ratio), and official domain authority identification (.gov, .edu, .ac.in).
- **Module 5: Evidence Evaluation**: Synthesizes supporting vs conflicting findings, multi-domain corroboration, limitations, and qualitative conclusions.
- **Module 6: Structured Research Reports**: Standardized JSON response schema including research ID, asset ID, providers executed, source URLs, similarity measurements, evidence items, and overall assessments.

---

## API Endpoints Reference

| Method | Endpoint | Description | Request Format |
|---|---|---|---|
| `GET` | `/health` | Microservice health check & provider availability | None |
| `GET` | `/api/v1/capabilities` | Supported media types, limits, active providers | None |
| `POST` | `/api/v1/research/text` | Web research for textual claims and articles | JSON (`TextResearchRequest`) |
| `POST` | `/api/v1/research/image` | Reverse image provenance and perceptual matching | Multipart Form (`file`, optional `reference_file`) |
| `POST` | `/api/v1/research/video` | Video keyframe extraction & published video search | Multipart Form (`file`, optional `title`) |
| `POST` | `/api/v1/research/document` | PDF document analysis, PII protection & similarity | Multipart Form (`file`, optional `reference_file`) |
| `POST` | `/api/v1/research/auto` | Multimodal auto-dispatch by file type or JSON text | Multipart or JSON |
| `POST` | `/api/v1/research/compare-reference` | Direct candidate vs reference comparative verification | Multipart or JSON (`ReferenceCompareRequest`) |

---

## Spring Boot Integration Contract

The Java Spring Boot backend (`localhost:8080`) communicates with this research engine on `http://127.0.0.1:8002`.

### 1. Verification of Text Claim
```http
POST /api/v1/research/text HTTP/1.1
Host: 127.0.0.1:8002
Content-Type: application/json
X-Internal-Token: <INTERNAL_SERVICE_TOKEN> (Optional)

{
  "text": "Press Information Bureau releases circular regarding public scholarship verification.",
  "title": "National Scholarship Circular 2024",
  "asset_id": "ASSET-10293",
  "metadata": {
    "issuer": "Ministry of Education",
    "document_type": "Official Circular"
  }
}
```

### 2. Document Verification Request (Multipart)
```http
POST /api/v1/research/document HTTP/1.1
Host: 127.0.0.1:8002
Content-Type: multipart/form-data; boundary=----WebKitFormBoundary

------WebKitFormBoundary
Content-Disposition: form-data; name="file"; filename="marksheet_candidate.pdf"
Content-Type: application/pdf

<PDF Binary Data>
------WebKitFormBoundary
Content-Disposition: form-data; name="reference_file"; filename="authentic_template.pdf"
Content-Type: application/pdf

<PDF Binary Data>
------WebKitFormBoundary
Content-Disposition: form-data; name="asset_id"

DOC-88219
------WebKitFormBoundary
Content-Disposition: form-data; name="consent_to_external_search"

false
------WebKitFormBoundary--
```

### 3. Response Structure (`ResearchReport`)
```json
{
  "research_id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "asset_id": "ASSET-10293",
  "research_type": "document",
  "search_queries": [
    "\"National Scholarship Circular 2024\"",
    "National Scholarship Circular 2024 official notification"
  ],
  "providers_executed": [
    {
      "name": "brave_search",
      "status": "missing_credentials",
      "details": "BRAVE_SEARCH_API_KEY not configured. Public document source discovery bypassed.",
      "duration_ms": 0.0
    }
  ],
  "source_urls": [],
  "sources": [],
  "reference_matches": [
    {
      "reference_id": "supplied_reference_document",
      "reference_url": null,
      "match_type": "text_similarity",
      "similarity_score": 0.9412,
      "details": {
        "token_sort_ratio": 0.965,
        "levenshtein_ratio": 0.912,
        "candidate_pages": 1,
        "reference_pages": 1
      }
    }
  ],
  "similarity_measurements": [
    {
      "metric": "sha256",
      "score": 0.0,
      "description": "Cryptographic SHA-256 document comparison",
      "is_match": false
    },
    {
      "metric": "rapidfuzz_token_sort_ratio",
      "score": 0.965,
      "description": "Document textual comparison (word order invariant)",
      "is_match": true
    }
  ],
  "supporting_evidence": [
    {
      "claim_or_observation": "High perceptual similarity (94.1%) observed with reference (text_similarity).",
      "source_url": null,
      "supporting": true,
      "reasoning": "Strong structural similarity observed under text_similarity. Possible common origin or derivative.",
      "confidence_assessment": "high_similarity_match"
    }
  ],
  "conflicting_evidence": [],
  "provider_availability": {
    "brave_search": "missing_credentials"
  },
  "research_limitations": [
    "External research providers not configured: brave_search. Web and provenance research operated with local analysis only.",
    "Document research performs text matching, metadata inspection, and issuer domain verification. Authoritative verification of official records (e.g., marksheets, certificates) requires authorized direct integration with certifying authorities (e.g., DigiLocker, NAD, or university registries)."
  ],
  "overall_assessment": {
    "status": "corroborated",
    "summary": "Candidate content exhibits strong structural alignment with known reference material.",
    "limitations": [
      "Authoritative verification requires direct integration with certifying registries."
    ],
    "recommendations": [
      "Inspect official records for publication timestamps and digital signatures."
    ]
  },
  "processing_duration_seconds": 0.045,
  "created_at": "2026-11-26T18:25:00.000000+00:00"
}
```

---

## Setup & Running Instructions

### 1. Create Virtual Environment and Install Dependencies
```powershell
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
```

### 2. Configure Environment Variables
Copy `.env.example` to `.env` and fill in any available API keys:
```env
RESEARCH_PORT=8002
RESEARCH_HOST=127.0.0.1
BRAVE_SEARCH_API_KEY=YOUR_BRAVE_API_KEY  # Optional for live web search
GOOGLE_APPLICATION_CREDENTIALS=path/to/service-account.json  # Optional for reverse image
INTERNAL_SERVICE_TOKEN=  # Optional for service authentication
```

### 3. Run Test Suite
```powershell
.\.venv\Scripts\python.exe -m pytest tests/ -v
```

### 4. Start the Research Microservice
```powershell
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8002
```
Interactive Swagger documentation is available at `http://127.0.0.1:8002/docs`.
