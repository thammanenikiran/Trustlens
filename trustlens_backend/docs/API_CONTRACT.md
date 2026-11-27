# TrustLens REST API Contract

Base URI: `/api/v1`

## 1. Authentication (`/auth`)
| Method | Endpoint | Description | Access |
|---|---|---|---|
| `GET` | `/auth/csrf` | Fetch CSRF token for Single-Page Applications | Public |
| `POST` | `/auth/register` | Register new user account | Public |
| `POST` | `/auth/login` | Authenticate and create HttpOnly session | Public |
| `POST` | `/auth/logout` | Terminate session and invalidate cookies | Authenticated |
| `GET` | `/auth/me` | Retrieve current authenticated user profile | Authenticated |
| `POST` | `/auth/verify-email` | Verify email with single-use token | Public |
| `POST` | `/auth/resend-verification` | Resend verification email | Public |
| `POST` | `/auth/forgot-password` | Request password reset token | Public |
| `POST` | `/auth/reset-password` | Set new password with valid token | Public |

## 2. Digital Assets (`/assets`)
| Method | Endpoint | Description | Access |
|---|---|---|---|
| `POST` | `/assets` | Multipart upload and register digital asset | Authenticated |
| `GET` | `/assets/{id}` | Get asset metadata by ID | Owner / Admin |
| `GET` | `/assets/{id}/download` | Stream private asset binary | Owner / Admin |
| `POST` | `/assets/{id}/versions` | Upload new version for existing asset | Owner / Admin |
| `GET` | `/assets/{id}/versions` | Retrieve version history list | Owner / Admin |
| `PATCH` | `/assets/{id}` | Update asset metadata (visibility) | Owner / Admin |
| `DELETE` | `/assets/{id}` | Archive / soft-delete asset | Owner / Admin |

## 3. Investigations (`/investigations`)
| Method | Endpoint | Description | Access |
|---|---|---|---|
| `POST` | `/investigations` | Start a new multimodal investigation | Authenticated |
| `GET` | `/investigations` | List authenticated user's investigations | Authenticated |
| `GET` | `/investigations/{id}` | Retrieve investigation details | Owner / Admin |
| `GET` | `/investigations/{id}/status` | Track job execution progression | Owner / Admin |
| `GET` | `/investigations/{id}/results` | Retrieve forensic analysis job results | Owner / Admin |
| `GET` | `/investigations/{id}/evidence` | Retrieve collected evidence items | Owner / Admin |
| `POST` | `/investigations/{id}/cancel` | Cancel in-progress investigation | Owner / Admin |
| `POST` | `/investigations/{id}/retry` | Retry failed jobs in investigation | Owner / Admin |

## 4. Provenance Engine (`/provenance`)
| Method | Endpoint | Description | Access |
|---|---|---|---|
| `GET` | `/provenance/{assetId}` | Get chronological event timeline | Authenticated |
| `GET` | `/provenance/{assetId}/timeline` | Explicit timeline endpoint | Authenticated |
| `GET` | `/provenance/{assetId}/graph` | Retrieve node/edge graph data | Authenticated |
| `GET` | `/provenance/{assetId}/validate` | Verify cryptographic hash chain | Authenticated |

## 5. Direct Verification (`/verification`)
| Method | Endpoint | Description | Access |
|---|---|---|---|
| `POST` | `/verification/hash` | Standalone SHA-256 registry match | Authenticated |
| `POST` | `/verification/signature` | PDF digital signature inspection | Authenticated |
| `POST` | `/verification/qr` | ZXing QR extraction from asset | Authenticated |
| `POST` | `/verification/compare` | Document text difference comparison | Authenticated |
| `GET` | `/verification/public/{id}` | Privacy-preserving public query | Public |

## 6. Trusted Issuers (`/issuers`)
| Method | Endpoint | Description | Access |
|---|---|---|---|
| `POST` | `/issuers/applications` | Submit issuer onboarding application | Authenticated |
| `GET` | `/issuers/applications/me` | View user's submitted applications | Authenticated |
| `POST` | `/issuers/documents` | Register official document into registry | Issuer / Admin |
| `GET` | `/issuers/documents` | List organization's registered docs | Issuer / Admin |
| `GET` | `/issuers/documents/{id}` | Get document record by ID | Issuer / Admin |
| `POST` | `/issuers/documents/{id}/revoke`| Revoke registered document | Issuer / Admin |

## 7. Reports & Notifications
| Method | Endpoint | Description | Access |
|---|---|---|---|
| `GET` | `/reports/{investigationId}` | Structured JSON investigation report | Owner / Admin |
| `GET` | `/reports/{investigationId}/download`| Download PDF, JSON, or CSV report | Owner / Admin |
| `GET` | `/notifications` | List user in-app notifications | Authenticated |
| `PATCH` | `/notifications/{id}/read` | Mark notification as read | Authenticated |
| `POST` | `/notifications/read-all` | Mark all notifications as read | Authenticated |

## 8. Administration (`/admin`)
| Method | Endpoint | Description | Access |
|---|---|---|---|
| `GET` | `/admin/stats` | Real-time database statistics | Admin |
| `GET` | `/admin/users` | List/search users with filters | Admin |
| `POST` | `/admin/users/{id}/suspend`| Suspend a user account | Admin |
| `POST` | `/admin/users/{id}/reactivate`| Reactivate a user account | Admin |
| `POST` | `/admin/users/{id}/roles` | Assign security roles to a user | Admin |
| `GET` | `/admin/issuers` | List issuer onboarding applications | Admin |
| `POST` | `/admin/issuers/{id}/approve` | Approve issuer application & grant role | Admin |
| `POST` | `/admin/issuers/{id}/reject` | Reject issuer application with reason | Admin |
| `GET` | `/admin/audit-logs` | Filter and retrieve audit trail logs | Admin |
| `GET` | `/admin/system-health` | Inspect JVM and memory metrics | Admin |
| `GET` | `/admin/integrations` | View integration connection status | Admin |
