# TrustLens – Frontend Architecture & Engineering Specification

## 1. Executive Overview

TrustLens is a client-side enterprise digital content investigation and provenance verification platform designed for subsequent production integration with a Java 21 / Spring Boot REST backend and Python FastAPI microservice architecture.

The core guiding research principle is **Provenance Not Detection**: rather than reducing complex multimodal media manipulation to brittle, black-box confidence scores, the architecture emphasizes verifiable chain-of-custody, cryptographic hashes, external source discovery, and institutional registry attestation.

---

## 2. Technology Stack & Constraints

- **Language Standard:** HTML5, CSS3, Vanilla JavaScript (ES6+ ES Modules)
- **Frameworks Prohibited:** No React, Angular, Vue, Next.js, or TypeScript.
- **Third-Party Libraries:**
  - Bootstrap 5 (Grid and Utility CSS)
  - Lucide Icons (Accessible SVG iconography)
  - Chart.js (Data visualizations with strict empty-state fallbacks)
  - Cytoscape.js (Interactive Directed Graph Provenance Visualizer)
  - Native Fetch API & AbortController

---

## 3. Strict Production Requirements ("Zero Mock Policy")

1. **No Simulated Data:** Zero hardcoded mock results, dummy users, fabricated charts, fake source URLs, or artificial confidence percentages.
2. **Honest System States:** Components support 7 distinct states:
   - Initial State
   - Loading State (Indeterminate, no fake percentages)
   - Empty State (Meaningful prompts like "Start your first investigation")
   - Success State (Confirmed backend response)
   - Error State (Status code mapping)
   - Unauthorized State (HTTP 401/403)
   - Service Unavailable State ("Service not connected")
3. **No Frontend Authentication Bypass:** Credentials and sessions are validated strictly via backend REST endpoints.
4. **No localStorage Token Storage:** Session security relies on HttpOnly cookies with CSRF tokens.

---

## 4. Directory & Module Structure

```
trustlens/
├── index.html                   # Public Homepage & Product Overview
├── assets/
│   ├── logo/                    # Original TrustLens SVG Wordmarks & Shields
│   └── images/                  # Architecture & Flow SVG Illustrations
├── css/
│   ├── variables.css            # Cyber-Security Navy/Teal Design Tokens
│   ├── reset.css & base.css     # Clean Modern Reset & Typography
│   ├── themes.css               # Light & Dark Theme Variable Overrides
│   ├── layout.css               # Shell, Collapsible Sidebar, Topbar, Grid
│   ├── components.css           # Buttons, Cards, Badges, Modals, Sliders
│   ├── utilities.css            # Margin, Padding, Flex, Display Helpers
│   └── responsive.css           # Tablet, Mobile Breakpoints, Drawer Nav
├── js/
│   ├── config/                  # App Configuration & Endpoint Registry
│   ├── core/                    # ApiClient, Session, Validation, ErrorHandler
│   ├── components/              # Sidebar, Navbar, FileUpload, Table, Graph, Chart
│   └── services/                # Modular API Service Wrappers
├── pages/
│   ├── public/                  # How It Works, Solutions, Verify Doc, About, Contact
│   ├── auth/                    # Login, Register, Verify Email, 2FA, Reset
│   ├── user/                    # Workspaces (Image, Video, Doc, Provenance, Results)
│   ├── issuer/                  # Registrar Portal (Bulk CSV, Requests, Revoke)
│   └── admin/                   # Platform Administration & Infrastructure Health
└── docs/                        # API Contracts, Architecture, Inventory, Testing
```

---

## 5. Visual Design System

- **Primary Navy:** `#0B1729`
- **Secondary Navy:** `#142C49`
- **Primary Teal:** `#0D9488`
- **Accent Teal:** `#2DD4BF`
- **Background (Light):** `#F8FAFC`
- **Surface (Light):** `#FFFFFF`
- **Primary Text:** `#0F172A`
- **Secondary Text:** `#64748B`
- **Border:** `#E2E8F0`
- **Success:** `#059669` | **Warning:** `#D97706` | **Danger:** `#DC2626`
- **Assessment Labels:** Verified provenance, Integrity verified, Integrity mismatch, Potentially manipulated, Potentially misleading, Unverified, Inconclusive, Analysis failed, Analysis pending.
