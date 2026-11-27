# TrustLens Security Architecture

## 1. Defense-in-Depth Model

TrustLens implements enterprise-grade security controls at every layer:

### Authentication & Sessions
- **Session Strategy**: State-managed HTTP sessions stored securely on the server.
- **Cookies**: `HttpOnly`, `SameSite=Lax` (dev) / `Strict` (prod), `Secure=true` in production profiles.
- **Password Storage**: Passwords hashed using **BCrypt** with work factor 12. No plaintext passwords or hashes are ever returned in API responses.
- **Single-Use Tokens**: Verification and password reset tokens are generated using `SecureRandom` (32 bytes Base64URL) and persisted exclusively as SHA-256 hashes.
- **Brute Force Protection**: `LoginAttemptService` locks accounts for 15 minutes after 5 consecutive failed attempts.

### Authorization & IDOR Prevention
- Strict Role-Based Access Control (`ROLE_USER`, `ROLE_ISSUER`, `ROLE_ADMIN`).
- Resource Ownership Checks: Every asset, investigation, document, and report checks `ownerId == currentUserId` or explicit institutional/admin privileges before granting read, write, or download permissions.
- Insecure Direct Object References (IDOR) are strictly blocked.

### CSRF & CORS
- **CSRF Protection**: Enforced using `CookieCsrfTokenRepository.withHttpOnlyFalse()` paired with `SpaCsrfTokenRequestHandler` (supporting `X-XSRF-TOKEN` headers).
- **CORS Policy**: Configured explicitly per environment; credentials allowed only with explicit origin allowlists (wildcard `*` with credentials is explicitly disallowed).

### File & Storage Security
- **Magic-Byte Inspection**: Apache Tika inspects binary byte signatures. Uploads claiming to be images or documents with disguised executable payloads (e.g. PE MZ headers) are quarantined immediately.
- **Path Traversal Protection**: User-supplied filenames are stripped of `..`, slashes, null bytes, and non-printable characters. Internal files are named using randomized UUIDs.
- **Private Storage**: Stored outside public web server roots and streamed only through authenticated, authorized endpoints.

### Audit Logging
- Every sensitive operation (login, upload, download, revocation, suspension, role change) writes an immutable record to `audit_logs` capturing actor ID, timestamp, outcome, and correlation ID.
