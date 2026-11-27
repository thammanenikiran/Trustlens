# TrustLens Backend Architecture

## 1. Modular Monolith Design

TrustLens utilizes a **Modular Monolith** architecture. All business capabilities are structured into cohesive, domain-driven modules inside a single independently deployable Spring Boot application.

### Package Layout
```
com.trustlens
├── config              # Global cross-cutting configs (Async, CORS, CSRF, OpenAPI)
├── common              # Universal base classes (ApiResponse, PageResponse, BaseEntity)
├── security            # Spring Security 6, session filters, rate-limiting, user details
├── auth                # Authentication, registration, email tokens, password recovery
├── user                # User profiles, security activity, self-service preferences
├── organization        # Institutional entities and membership
├── issuer              # Authoritative document registry and issuer applications
├── storage             # Storage abstraction (LocalPrivate, S3/MinIO), magic-byte validation
├── asset               # Digital asset lifecycle and parent-child versioning
├── investigation       # Investigation lifecycle, authenticity status vs processing status
├── job                 # Asynchronous background job queue and execution
├── verification        # Forensic engines (Hash, Tika metadata, PDF signatures, QR, comparison)
├── provenance          # Tamper-evident hash chaining and lineage graph
├── comparison          # Document text diffing and structural comparison
├── evidence            # Multi-modal evidence item collection and deterministic assessment
├── report              # Real-time report generation (JSON, PDF via PDFBox, CSV)
├── notification        # Database-backed in-app alerts and mail dispatching
├── audit               # Immutable system audit trail with correlation ID tracking
├── admin               # Administrative metrics, moderation, and approval APIs
├── integration         # Outbound HTTP client contracts (AI engine, Research engine, DigiLocker)
├── exception           # Centralized exception handling (@RestControllerAdvice)
└── util                # Cryptographic hash and token utilities
```

## 2. Separation of Concerns
- **Controllers**: Strictly handle HTTP routing, DTO validation, and response wrapping (`ApiResponse<T>`). No business logic or database queries exist in controllers.
- **Services**: Enforce domain rules, transactional boundaries (`@Transactional`), permission checks, and event publication.
- **Repositories**: Standard Spring Data JPA interfaces with parameterized JPQL queries.
- **DTOs & Mappers**: JPA entities are never leaked over REST endpoints; records and custom DTOs format all incoming and outgoing payloads.
- **Storage Abstraction**: File binaries are stored outside the database using `StorageService`, storing only storage keys, hashes, and metadata in MySQL.
