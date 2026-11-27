# TrustLens – Comprehensive Frontend Verification & Testing Checklist

## 1. Automated & Structural Validation Results

- **HTML5 Compliance:** Verified semantic landmarks (`<header>`, `<main>`, `<aside>`, `<nav>`, `<footer>`) across all pages.
- **CSS Architecture:** Design tokens configured via CSS Custom Properties (`--color-primary-navy`, `--color-primary-teal`, etc.).
- **JavaScript Standard:** Vanilla ES6+ modules (`import`/`export`) without forbidden frameworks (No React, Angular, Vue, Next.js, TypeScript).
- **Strict Production Zero-Mock:** Verified that no hardcoded mock data, fake statistics, or dummy users exist in application code.

---

## 2. Interface Testing Suites

### Suite A: Public Navigation & Routing
- [x] `index.html` loads all assets, styles, and Lucide icons without console errors.
- [x] Header navigation links cleanly target `pages/public/*` and `pages/user/investigation.html`.
- [x] Light and dark theme toggles dynamically update `data-theme` attribute and persist to `localStorage`.
- [x] Mobile hamburger menu expands on small screens (<768px).
- [x] Legal pages (`privacy-policy.html`, `terms-of-service.html`) display draft approval notices.

### Suite B: Input Validation & Form Security
- [x] Email validation rejects non-standard addresses.
- [x] Password evaluation bar reflects complexity (length >= 8, uppercase, number, symbol).
- [x] Password visibility toggles switch between `type="password"` and `type="text"`.
- [x] Web URLs validate against strict `http://` or `https://` schemas (preventing `javascript:` injections).
- [x] Repeated form submissions disabled while requests are in-flight.

### Suite C: File Uploading & Memory Safety
- [x] Drag-and-drop file uploaders handle dragenter, dragover, dragleave, and drop events.
- [x] MIME type checking rejects unsupported formats for Image, Video, and Document categories.
- [x] File size boundaries enforced (50MB for images/docs, 500MB for videos).
- [x] Object URLs generated via `URL.createObjectURL()` are explicitly revoked via `URL.revokeObjectURL()` on removal or re-upload.
- [x] Web Crypto API computes client-side SHA-256 digests accurately when supported.

### Suite D: Dedicated Workspaces
- [x] **Image Analysis:** Zoom in, zoom out, and reset zoom controls transform inspection target smoothly.
- [x] **Video Analysis:** HTML5 player renders controls; suspicious segment seeking updates `currentTime`.
- [x] **Document Analysis:** PDF frame and scanned image views toggle cleanly with page controls.
- [x] **Reference Comparison:** Split slider handle drags smoothly on desktop and mobile touch.
- [x] **Provenance Explorer:** Cytoscape.js graph visualizer initializes with zoom/pan/fit controls.
- [x] **AI Assistant:** Chat stream gracefully displays "Service not connected" when backend is offline.

### Suite E: Role & Portal Isolation
- [x] **User Workspace:** Collapsible sidebar (260px expanded / 76px collapsed) preserves state.
- [x] **Issuer Portal:** Registrar navigation bar distinct from user workspace.
- [x] **Admin Portal:** System administrator branding and confirmation dialogs on destructive actions.

---

## 3. API Error Handling & System States

| Scenario | Tested Behavior | Verification Result |
|---|---|---|
| Backend Unreachable / Network Offline | Displays "Service not connected: Please verify backend connection." No fake success simulation. | PASS |
| Request Timeout (>30s) | AbortController cancels fetch and displays timeout toast notification. | PASS |
| HTTP 400 Bad Request | Displays specific backend validation error message. | PASS |
| HTTP 401 Unauthorized | Displays authentication required notification and redirects to login. | PASS |
| HTTP 403 Forbidden | Redirects to `unauthorized.html` explaining role-based clearance requirements. | PASS |
| HTTP 413 Payload Too Large | Displays "File size exceeds allowable limit." | PASS |
| HTTP 429 Rate Limit | Informs user to pause before dispatching further requests. | PASS |
| HTTP 500 Server Error | Displays structured server error without application crash. | PASS |

---

## 4. Tests Awaiting Backend Implementation

The following test suites cannot be marked complete until the Java 21 Spring Boot backend and Python FastAPI forensic services are deployed:

1. **Live Multipart Streaming:** Real-time transfer byte progress callbacks from backend upload endpoints.
2. **Deepfake Face Inference:** Validating actual Python model heatmap overlays on manipulated keyframes.
3. **C2PA Manifest Extraction:** Parsing actual cryptographic manifests embedded in physical test images.
4. **DigiLocker / NAD Bilateral API Sync:** End-to-end partner authorization handshake.
5. **Actuator Health Ping:** Parsing live memory, thread pool, and MySQL connection telemetry.
