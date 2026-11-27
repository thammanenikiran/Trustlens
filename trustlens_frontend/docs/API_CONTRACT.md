# TrustLens – REST API Specification & Backend Contract

**Document Version:** 1.0.0-PROPOSED  
**Architecture Target:** Java 21 / Spring Boot 3.x / Spring Security / Spring Data JPA / MySQL / Python FastAPI Microservice  
**Base Path:** `/api/v1`  
**Security Model:** HttpOnly Secure Session Cookies (`JSESSIONID`) or Bearer Attestation Tokens; CSRF Header `X-XSRF-TOKEN` on mutating verbs.

---

## 1. Global Standards & Conventions

### 1.1 Status Codes
| HTTP Status | Semantics & Application |
|---|---|
| `200 OK` | Request succeeded. Response body contains requested resource or results. |
| `201 Created` | Resource registered successfully. `Location` header provided. |
| `204 No Content` | State change succeeded with no body returned. |
| `400 Bad Request` | Missing required parameters, invalid format, or malformed JSON. |
| `401 Unauthorized` | Session missing or expired. Redirects frontend to login. |
| `403 Forbidden` | Authenticated user lacks required role (`ISSUER`, `ADMIN`). |
| `404 Not Found` | Asset, investigation, or route does not exist. |
| `409 Conflict` | Document hash or identifier already exists in registry. |
| `413 Payload Too Large` | Binary file exceeds configured upload limit. |
| `422 Unprocessable Entity` | Semantic validation failed on file structure or metadata. |
| `429 Too Many Requests` | Rate limit exceeded. `Retry-After` header returned. |
| `500 Internal Server Error` | Unhandled backend exception. |
| `502 / 503 / 504 Unavailable` | Microservice or AI model pipeline unreachable. |

### 1.2 Standard Error Response Payload
All non-2xx responses MUST conform to this JSON schema:
```json
{
  "timestamp": "2026-11-26T12:00:00Z",
  "status": 400,
  "error": "BAD_REQUEST",
  "code": "INVALID_FILE_FORMAT",
  "message": "The uploaded media stream is not a supported image MIME type.",
  "path": "/api/v1/investigations",
  "details": [
    { "field": "file", "issue": "Expected image/jpeg or image/png, got application/octet-stream" }
  ]
}
```

### 1.3 Standard Pagination Envelope
Endpoints returning collections support `page` (0-indexed) and `limit`:
```json
{
  "items": [],
  "page": 0,
  "limit": 20,
  "totalItems": 142,
  "totalPages": 8,
  "hasNext": true
}
```

---

## 2. Authentication & Session (`/api/v1/auth`)

### 2.1 User Registration
- **Endpoint:** `POST /api/v1/auth/register`
- **Request Body (JSON):**
  ```json
  {
    "name": "Dr. Sarah Connor",
    "email": "sarah@institution.org",
    "role": "INVESTIGATOR", // "INVESTIGATOR" | "ISSUER" | "ENTERPRISE"
    "password": "StrongPassword!2026"
  }
  ```
- **Response `201 Created`:**
  ```json
  {
    "id": "usr_948f219a",
    "email": "sarah@institution.org",
    "status": "PENDING_VERIFICATION",
    "message": "Activation email dispatched."
  }
  ```

### 2.2 User Login
- **Endpoint:** `POST /api/v1/auth/login`
- **Request Body:**
  ```json
  {
    "email": "sarah@institution.org",
    "password": "StrongPassword!2026",
    "rememberMe": false
  }
  ```
- **Response `200 OK`:** Sets `Set-Cookie: JSESSIONID=...; HttpOnly; Secure; SameSite=Strict`
  ```json
  {
    "id": "usr_948f219a",
    "name": "Dr. Sarah Connor",
    "email": "sarah@institution.org",
    "role": "INVESTIGATOR"
  }
  ```

### 2.3 User Logout
- **Endpoint:** `POST /api/v1/auth/logout`
- **Response `204 No Content`:** Invalidates session cookie.

### 2.4 Current Authenticated Session
- **Endpoint:** `GET /api/v1/auth/me`
- **Response `200 OK`:** User entity. Returns `401 Unauthorized` if not authenticated.

---

## 3. Investigations (`/api/v1/investigations`)

### 3.1 Create Investigation
- **Endpoint:** `POST /api/v1/investigations`
- **Content-Type:** `multipart/form-data`
- **Form Fields:**
  - `file`: Binary file (Image, Video, Document)
  - `category`: `image` | `video` | `document`
  - `title`: Optional investigation label
  - `sourceUrl`: Optional observed web URL
  - `contextClaim`: Optional user-stated context
  - `options`: JSON string `{ metadata: true, forensic: true, sourceDiscovery: false, c2pa: true, hash: true }`
  - `referenceFile`: Optional secondary binary for reference comparison
- **Response `201 Created`:**
  ```json
  {
    "id": "inv_88294a",
    "status": "PENDING",
    "category": "image",
    "hash": "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
    "createdAt": "2026-11-26T12:30:00Z"
  }
  ```

### 3.2 Get Investigation Results
- **Endpoint:** `GET /api/v1/investigations/{id}/results`
- **Response `200 OK`:**
  ```json
  {
    "id": "inv_88294a",
    "title": "Press Conference Image",
    "category": "image",
    "status": "COMPLETED",
    "assessment": "Potentially manipulated",
    "hash": "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
    "summary": "Error level analysis detected localized high-frequency compression variance in region (x: 240, y: 180).",
    "c2paStatus": "No manifest present",
    "signatureStatus": "Unsigned",
    "registryStatus": "Not registered in trusted database",
    "forensicFindings": "Copy-move clone contours detected across 3 candidate blocks.",
    "modelConfidence": 0.84,
    "createdAt": "2026-11-26T12:30:00Z"
  }
  ```

---

## 4. Source Discovery (`/api/v1/sources`)

### 4.1 Dispatch Search Query
- **Endpoint:** `POST /api/v1/sources/search`
- **Content-Type:** `multipart/form-data`
- **Form Fields:** `file`, `provider`, `earliestDate`
- **Response `200 OK`:**
  ```json
  {
    "queryHash": "e3b0c44298fc1c149afbf4c8...",
    "items": [
      {
        "id": "src_1",
        "title": "Original News Coverage (Nov 2024)",
        "url": "https://example.org/news/original-story",
        "domain": "example.org",
        "publishedDate": "2024-11-12",
        "similarity": 0.94,
        "thumbUrl": "/api/v1/thumbnails/src_1"
      }
    ]
  }
  ```

---

## 5. Provenance & Assets (`/api/v1/assets`, `/api/v1/provenance`)

### 5.1 Register Authoritative Asset
- **Endpoint:** `POST /api/v1/assets`
- **Content-Type:** `multipart/form-data`
- **Fields:** `file`, `name`, `category`, `owner`, `visibility`
- **Response `201 Created`:** Asset metadata with immutable SHA-256 and QR verification token.

### 5.2 Get Provenance Graph
- **Endpoint:** `GET /api/v1/provenance/{assetId}`
- **Response `200 OK`:**
  ```json
  {
    "assetId": "ast_9942a",
    "nodes": [
      { "id": "n1", "label": "Original Capture", "type": "source", "actor": "Press Agency", "timestamp": "2024-10-01" },
      { "id": "n2", "label": "C2PA Claim Signed", "type": "signature", "actor": "Canon Firmware", "timestamp": "2024-10-01" },
      { "id": "n3", "label": "Editorial Crop", "type": "modification", "actor": "Photo Desk", "timestamp": "2024-10-02" }
    ],
    "edges": [
      { "source": "n1", "target": "n2", "label": "signed" },
      { "source": "n2", "target": "n3", "label": "transformed" }
    ]
  }
  ```

---

## 6. Official Document Verification (`/api/v1/verification`)

### 6.1 Verify Official Marksheet / Certificate
- **Endpoint:** `POST /api/v1/verification/official-document`
- **Content-Type:** `multipart/form-data`
- **Fields:** `file`, `category`, `issuingOrganization`, `documentId`, `method`
- **Response `200 OK`:**
  ```json
  {
    "verificationId": "vdoc_49182a",
    "documentId": "REG-2024-88492",
    "issuer": "Stanford University",
    "status": "VERIFIED",
    "registryMatch": true,
    "hashMatch": true,
    "tamperingDetected": false
  }
  ```
