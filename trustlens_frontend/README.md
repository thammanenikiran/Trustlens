# TrustLens – AI-Powered Multimodal Digital Content Authentication and Provenance Verification System

```
  ████████╗██████╗ ██╗   ██╗███████╗████████╗██╗     ███████╗███╗   ██╗███████╗
  ╚══██╔══╝██╔══██╗██║   ██║██╔════╝╚══██╔══╝██║     ██╔════╝████╗  ██║██╔════╝
     ██║   ██████╔╝██║   ██║███████╗   ██║   ██║     █████╗  ██╔██╗ ██║███████╗
     ██║   ██╔══██╗██║   ██║╚════██║   ██║   ██║     ██╔══╝  ██║╚██╗██║╚════██║
     ██║   ██║  ██║╚██████╔╝███████║   ██║   ███████╗███████╗██║ ╚████║███████║
     ╚═╝   ╚═╝  ╚═╝ ╚═════╝ ╚══════╝   ╚═╝   ╚══════╝╚══════╝╚═╝  ╚═══╝╚══════╝
```

> **Original Research Concept:** Provenance Not Detection  
> **Tagline:** Trace the Origin. Verify the Evidence. Establish Trust.

TrustLens is a commercially deployable enterprise cybersecurity SaaS platform designed for digital content investigation, media forensic analysis, reverse internet source discovery, and cryptographic provenance verification.

---

## 1. Platform Identity & Architecture

TrustLens rejects the conventional, brittle approach of black-box "deepfake detection" in favor of verifiable cryptographic evidence and origin reconstruction.

### Supported Multimodal Workspaces:
- **Image Forensic Workspace:** EXIF metadata extraction, copy-move clone detection, Error Level Analysis (ELA) forensic heatmaps, reverse image candidate search, and SHA-256 fingerprinting.
- **Video Investigation Workspace:** HTML5 inspection player, temporal frame consistency, facial boundary manipulation, lip-sync audio alignment, keyframe gallery, and suspicious timestamp navigation.
- **Document Verification Workspace:** Academic marksheets, degree certificates, contracts, OCR text extraction, font baseline consistency, layout tampering detection, digital signatures (X.509), and QR payload validation.
- **Reference Comparison Workspace:** Synchronized side-by-side inspection, split slider comparison, and structural diff analysis.
- **Internet Source Discovery:** Multi-index query dispatcher for surfacing earliest observed web occurrences with mandatory user privacy consent.
- **Provenance Explorer:** Cytoscape.js interactive directed graph tracking origin inceptions, transformations, versions, actors, and verification milestones.

---

## 2. Technology Stack

- **Frontend Core:** HTML5, CSS3 (Custom Design Tokens), Vanilla JavaScript (ES6+ ES Modules)
- **CSS Framework:** Bootstrap 5 (Grid and Utility classes)
- **Iconography:** Lucide Icons
- **Visualizations:** Chart.js (Dashboard activity & distribution metrics)
- **Graph Visualizer:** Cytoscape.js (Interactive provenance graph)
- **Target Backend (Future):**
  - Java 21 / Spring Boot 3.x
  - Spring Security (HttpOnly Session & CSRF Protection)
  - Spring Data JPA & MySQL
  - Python FastAPI Microservice for AI & Forensic Processing

---

## 3. Strict Production Requirements ("Zero Mock Policy")

In strict adherence to enterprise requirements:
- **No Mock Data:** Zero dummy users, artificial confidence percentages, fake source URLs, or fabricated statistics.
- **Honest System States:** Displays meaningful empty states and "Service not connected" indicators until connected to live backend APIs.
- **No Insecure Storage:** No authentication tokens or secrets stored in `localStorage`.
- **Memory Safety:** Temporary object URLs created for media previews are revoked via `URL.revokeObjectURL()`.

---

## 4. Four Portal Application Structure

1. **Public Website (`index.html`, `pages/public/*`):**
   - High-impact cybersecurity SaaS homepage, service overview, How It Works (5-stage pipeline), industry solutions, official document verification, about, contact, and legal pages.
2. **Authenticated User Workspace (`pages/user/*`):**
   - Collapsible dashboard sidebar, unified investigation launcher, image/video/document forensic workspaces, reference comparison slider, source discovery, Cytoscape provenance explorer, trusted asset registry, audit history, reports, AI investigation assistant, notifications, and settings.
3. **Authorized Issuer Portal (`pages/issuer/*`):**
   - Registrar workspace for universities, examination boards, and enterprises to register authoritative credentials, bulk CSV ingestion, verification request queue, and credential revocation ledger.
4. **Administrator Portal (`pages/admin/*`):**
   - Enterprise platform governance: user directory, issuer accreditation approvals, immutable audit logs, Python FastAPI model monitor, external connectors (DigiLocker, NAD), and system health telemetry.

---

## 5. Local Setup & Execution Instructions

Because TrustLens is architected cleanly with standard HTML5 and ES modules, it requires no Node.js compilation, bundling, or heavy build dependencies.

### Running with a Local Static Web Server:

You can serve the workspace from its root directory using Python or any HTTP server:

```powershell
# Option 1: Python 3 HTTP Server
python -m http.server 3000

# Option 2: Node npx serve / live-server
npx serve . -p 3000
```

Open your browser to:
```
http://localhost:3000/
```

### Configurable Backend Endpoint:
By default, the API client connects to `/api/v1`. To configure a development API base URL, set the global variable before scripts execute or update `js/config/app-config.js`:
```javascript
window.__TRUSTLENS_API_URL__ = 'http://localhost:8080/api/v1';
```

---

## 6. Project Documentation Index

- [API Contract](docs/API_CONTRACT.md): Comprehensive REST API contract for Spring Boot and FastAPI endpoints.
- [Frontend Architecture](docs/FRONTEND_ARCHITECTURE.md): Design system tokens, directory structure, and state handling.
- [Page Inventory](docs/PAGE_INVENTORY.md): Catalog of all 32 application pages and their integration readiness.
- [Testing Checklist](docs/TESTING_CHECKLIST.md): Verification suites, error handling scenarios, and pending backend tests.

---

## 7. License & Compliance Notice

&copy; 2026 TrustLens Project. All rights reserved. Commercial deployment subject to final institutional accreditation and backend security audit.
