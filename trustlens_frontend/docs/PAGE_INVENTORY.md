# TrustLens – Comprehensive Page Inventory

This document catalogs all user-facing interfaces across the four dedicated portal experiences.

---

## 1. Public Website Experience

| File Path | Page Title | Primary Purpose | Key Components | Backend Integration Status |
|---|---|---|---|---|
| `index.html` | TrustLens Homepage | High-level product overview, service cards, methodology workflow, and target sectors | Navbar, Hero SVG, Service Cards, Theme Switcher | Complete / Ready for Spring Boot |
| `pages/public/how-it-works.html` | How It Works | Technical 5-stage provenance pipeline explanation | Architecture Cards, Step Indicators | Complete / Static Informational |
| `pages/public/solutions.html` | Industry Solutions | Target sector use-cases (Universities, Media, HR, Insurance) | Sector Cards, Portal Redirection Links | Complete / Static Informational |
| `pages/public/verify-document.html` | Official Document Verification | Direct public document submission with institutional depository connector status | Dropzone Uploader, Status Dossier, Radios | Ready for `/api/v1/verification/official-document` |
| `pages/public/about.html` | About TrustLens | Research origin ("Provenance Not Detection") and principles | Editorial Cards, Quote Blocks | Complete / Static Informational |
| `pages/public/contact.html` | Contact & Inquiries | Enterprise inquiry dispatch with client-side validation | Validated Form, API Dispatcher | Ready for `/api/v1/contact/inquiries` |
| `pages/public/privacy-policy.html` | Privacy Policy | Data minimization & external search consent disclosure | Legal Alert Banner (Pending Approval) | Complete / Legal Review Pending |
| `pages/public/terms-of-service.html` | Terms of Service | Usage scope, registrar liability & evidence disclaimers | Legal Alert Banner (Pending Approval) | Complete / Legal Review Pending |

---

## 2. Authentication Interfaces

| File Path | Page Title | Primary Purpose | Key Components | Backend Integration Status |
|---|---|---|---|---|
| `pages/auth/login.html` | Sign In | Credential authentication with HttpOnly cookie support | Password Toggle, Validation, Alert Box | Ready for `/api/v1/auth/login` |
| `pages/auth/register.html` | Register | New user account creation with password strength meter | Real-time Strength Meter, Role Selector | Ready for `/api/v1/auth/register` |
| `pages/auth/verify-email.html` | Verify Email | Token-based email verification via URL query string | Indeterminate Loader, Status Box | Ready for `/api/v1/auth/verify-email` |
| `pages/auth/forgot-password.html` | Forgot Password | Request password recovery link | Email Validator, Dispatcher | Ready for `/api/v1/auth/forgot-password` |
| `pages/auth/reset-password.html` | Reset Password | Token-based password updating | Password Strength Meter, Validator | Ready for `/api/v1/auth/reset-password` |
| `pages/auth/two-factor.html` | Two-Factor Auth | 6-digit TOTP verification code input | Monospace Code Input, Validator | Ready for `/api/v1/auth/2fa/verify` |
| `pages/auth/verification-pending.html` | Verification Pending | Post-registration notice instructing email check | Notice Card, Resend Dispatcher | Complete |
| `pages/auth/session-expired.html` | Session Expired | Notification of session expiration with sign-in link | Alert Box, Action CTA | Complete |
| `pages/auth/unauthorized.html` | 403 Unauthorized | Role-based access rejection notification | Warning Badge, Redirection Links | Complete |

---

## 3. Authenticated User Workspace

| File Path | Page Title | Primary Purpose | Key Components | Backend Integration Status |
|---|---|---|---|---|
| `pages/user/overview.html` | Workspace Dashboard | KPI metrics, Chart.js activity & distribution, recent audits | Collapsible Sidebar, KPI Cards, Charts, Tables | Ready for `/api/v1/investigations/dashboard-stats` |
| `pages/user/investigation.html` | New Investigation | Unified file ingestion (Image, Video, Doc) with consent checks | Dropzone, Consent Check, Module Toggles | Ready for `POST /api/v1/investigations` |
| `pages/user/image-analysis.html` | Image Forensics | EXIF, copy-move detection, and forensic heatmaps | Zoom/Pan Viewport, Heatmap Box, EXIF Panel | Ready for `/api/v1/investigations/image-forensics` |
| `pages/user/video-analysis.html` | Video Analysis | Deepfake face consistency, lip-sync audio, and keyframes | HTML5 Player, Timestamp Navigation, Keyframes | Ready for `/api/v1/investigations/video-forensics` |
| `pages/user/document-analysis.html` | Document Analysis | OCR text tokens, font layout tampering, and QR validation | Document Viewer, OCR Stream, Signature Panel | Ready for `/api/v1/investigations/document-forensics` |
| `pages/user/reference-comparison.html` | Reference Comparison | Side-by-side split visual comparison slider | Comparison Slider, Hash Compare, Diff Box | Ready for `/api/v1/verification/compare` |
| `pages/user/source-discovery.html` | Source Discovery | Query web repositories for candidate originals | Query Uploader, Search Filters, Results Grid | Ready for `/api/v1/sources/search` |
| `pages/user/provenance.html` | Provenance Explorer | Interactive Cytoscape.js directed graph visualizer | Cytoscape Viewport, Details Inspector, Toolbar | Ready for `/api/v1/provenance/{assetId}` |
| `pages/user/results.html` | Investigation Results | Evidence-based dossier with nuanced assessment badges | Assessment Header, Dossier, Export Actions | Ready for `/api/v1/investigations/{id}/results` |
| `pages/user/registry.html` | Trusted Registry | Authoritative asset registration & hash lookup | Accessible Modal, Asset Table, Uploader | Ready for `/api/v1/assets` |
| `pages/user/history.html` | Investigation History | Filterable and searchable investigation audit trail | Search Bar, Category Filters, Data Table | Ready for `GET /api/v1/investigations` |
| `pages/user/reports.html` | Evidence Reports | Export audit findings in PDF, JSON, and CSV formats | Export Hub Cards, Reports Table | Ready for `/api/v1/reports` |
| `pages/user/assistant.html` | AI Assistant | Natural language forensic queries without fake chatbot responses | Chat Stream, Context Selector, Suggestions | Ready for `/api/v1/assistant/chat` |
| `pages/user/notifications.html` | Notifications | System alerts and investigation completion triggers | Notification Stream, Type Badges | Ready for `/api/v1/notifications` |
| `pages/user/settings.html` | Account Settings | Retention policies, profile preferences, and account deletion | Validated Forms, Policy Selectors | Ready for User Settings API |
| `pages/user/help.html` | Help & Support | Architectural manuals, API specifications, and guides | Resource Cards, Contract Links | Complete |

---

## 4. Authorized Issuer Portal

| File Path | Page Title | Primary Purpose | Key Components | Backend Integration Status |
|---|---|---|---|---|
| `pages/issuer/overview.html` | Issuer Overview | Registrar attestation metrics, pending verification requests | Issuer KPI Strip, Inbound Queue Table | Ready for `/api/v1/issuer/stats` |
| `pages/issuer/register-document.html` | Register Document | Individual academic marksheet & certificate registration | Validated Form, File Uploader, Status Box | Ready for `POST /api/v1/issuer/documents` |
| `pages/issuer/bulk-registration.html` | Bulk CSV Registration | Batch CSV upload for thousands of student records | CSV Dropzone, Template Download, Ingestion | Ready for `/api/v1/issuer/documents/bulk` |
| `pages/issuer/registered-documents.html` | Registered Documents | Active institutional credential ledger with revocation actions | Searchable Data Table, Revoke Handlers | Ready for `GET /api/v1/issuer/documents` |
| `pages/issuer/verification-requests.html` | Verification Requests | Review background queries from employers & verifiers | Actionable Queue Table, Approve/Reject Actions | Ready for `/api/v1/issuer/verification-requests` |
| `pages/issuer/revoked-documents.html` | Revoked Credentials | Invalidation audit trail with cancellation reasons | Immutable Revocation Table | Ready for `/api/v1/issuer/documents/revoked` |
| `pages/issuer/organization-profile.html` | Organization Profile | University accreditation status, public key credentials | Form Inputs, Key Display Box | Ready for `/api/v1/issuer/profile` |
| `pages/issuer/reports.html` | Issuer Reports | Registrar compliance and verification volume audits | Empty State / Report Queue | Ready for Issuer Reports API |
| `pages/issuer/settings.html` | Issuer Settings | Webhook callback configuration and API secrets | Credentials Box, URL Input | Ready for Issuer Settings API |

---

## 5. Administrator Portal

| File Path | Page Title | Primary Purpose | Key Components | Backend Integration Status |
|---|---|---|---|---|
| `pages/admin/overview.html` | Admin Overview | Platform-wide user metrics, pending issuer applications, audit trail | Admin KPIs, Approvals Table, Audit Table | Ready for `/api/v1/admin/overview-stats` |
| `pages/admin/users.html` | User Management | Account directory, role elevation, and account suspension | Filterable User Table, Suspend Handlers | Ready for `/api/v1/admin/users` |
| `pages/admin/issuers.html` | Issuer Approvals | Institutional accreditation review queue | Application Review Table, Approve/Reject | Ready for `/api/v1/admin/issuers` |
| `pages/admin/audit-logs.html` | Security Audit Logs | Read-only immutable ledger of all system operations | Immutable Event Table | Ready for `/api/v1/admin/audit-logs` |
| `pages/admin/ai-models.html` | AI Model Status | Python FastAPI inference engine latency & model status | Model Status Table, Telemetry Badges | Ready for `/api/v1/admin/ai-models` |
| `pages/admin/integrations.html` | External Integrations | Configure DigiLocker, NAD, and search provider secrets | Connector Cards, Status Badges | Ready for `/api/v1/admin/integrations` |
| `pages/admin/system-health.html` | System Health | Real-time Java 21, MySQL, Actuator, and microservice status | Component Health Cards, Telemetry Box | Ready for `/api/v1/admin/system-health` |
| `pages/admin/settings.html` | Configuration | Global upload size limits, session timeouts, and rate limits | Policy Forms, Security Toggles | Ready for `/api/v1/admin/settings` |
