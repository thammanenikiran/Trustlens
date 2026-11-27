# TrustLens Backend

> **TrustLens – AI-Powered Multimodal Digital Content Authentication and Provenance Verification System**  
> *Original Research Concept: Provenance Not Detection*  
> *Tagline: Trace the Origin. Verify the Evidence. Establish Trust.*

---

## 1. Overview

TrustLens is a production-oriented enterprise backend responsible for managing multimodal digital content investigations across images, videos, and documents. Built on **Spring Boot 3.3.5** and **Java 21**, TrustLens provides cryptographic integrity verification, tamper-evident provenance tracking, digital signature inspection, QR code verification, document comparison, and trusted issuer registries.

TrustLens strictly adheres to the principle **"Provenance Not Detection"**: authenticity is established by verifiable evidence, institutional trust anchors, and unbroken historical lineage—never by unexplainable or arbitrary probabilistic guessing.

---

## 2. Technology Stack

- **Runtime & Language**: Java 21 (Tested on Java 25 / Java 21 LTS)
- **Framework**: Spring Boot 3.3.5
- **Build System**: Apache Maven 3.9.x & Maven Wrapper (`mvnw`)
- **Persistence & ORM**: Spring Data JPA, Hibernate 6.x
- **Database**: MySQL 8.x
- **Database Migrations**: Flyway 10.x
- **Security**: Spring Security 6.3+, BCrypt (strength 12), HttpOnly cookie session management, CSRF protection with SPA token resolution
- **Content Inspection & Forensics**:
  - Apache Tika 2.9.2 (Magic bytes file signature detection & metadata extraction)
  - Apache PDFBox 3.0.3 (PDF parsing, digital signature verification, rendering)
  - Bouncy Castle 1.78.1 (CMS/PKCS#7 cryptographic certificate & signature verification)
  - ZXing 3.5.3 (QR code detection and decoding)
- **API Documentation**: Springdoc OpenAPI / Swagger UI 2.6.0
- **Testing**: JUnit 5, Mockito, Testcontainers MySQL, H2 In-Memory DB

---

## 3. Project Configuration & Application Profiles

TrustLens uses standard Spring profiles:
- `dev`: Default profile. Uses local MySQL instance, detailed logging, local private storage.
- `test`: Used during automated test runs. Uses in-memory H2 database (MySQL compatibility mode) with isolated storage roots.
- `prod`: Hardened security settings, enforced SSL connections to MySQL, strict cookie SameSite policies.

### Environment Configuration
Copy `.env.example` to supply configuration variables:
```bash
cp .env.example .env
```
*Note: Spring Boot does not natively read `.env` files directly at runtime; pass these as OS environment variables, container environment variables, or through JVM properties (`-Dspring.datasource.password=...`).*

---

## 4. Building and Running

### Build JAR and Run Tests
```bash
# Using Maven Wrapper (Windows PowerShell)
.\mvnw.cmd clean package

# Using installed Maven
mvn clean package
```

### Running Locally (Dev Profile)
```bash
# Run Spring Boot application
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev
```
The application starts at `http://localhost:8080`.

### Swagger UI & OpenAPI Specification
- **Interactive Swagger UI**: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- **OpenAPI JSON Spec**: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

---

## 5. Controlled Administrator Provisioning

TrustLens does **not** insert hardcoded administrator accounts into migrations or source code.
To provision an initial administrator safely upon first boot:
Set the environment variables:
```bash
$env:ADMIN_PROVISION_EMAIL="admin@trustlens.internal"
$env:ADMIN_PROVISION_PASSWORD="ChangeThisStrongPassword!2026"
```
On boot, `AdminInitializer` checks if the configured email exists. If not, it creates the administrator account with `ROLE_ADMIN` and `ROLE_USER` safely encoded with BCrypt.

---

## 6. Postman Collection & Testing

- **Postman Collection**: [trustlens-api-collection.json](./trustlens-api-collection.json)
- **Postman Environment**: [trustlens-api-environment.json](./trustlens-api-environment.json)

Import both files into Postman to execute complete workflows:
1. `GET /api/v1/auth/csrf` -> Fetch CSRF token
2. `POST /api/v1/auth/register` -> Register user
3. `POST /api/v1/auth/login` -> Authenticate and acquire session cookie
4. `POST /api/v1/assets` -> Upload digital file
5. `POST /api/v1/investigations` -> Run investigation lifecycle
6. `GET /api/v1/provenance/{assetId}/validate` -> Verify provenance chain
7. `GET /api/v1/reports/{investigationId}/download?format=pdf` -> Download PDF report

---

## 7. Architecture Documentation

Detailed documentation is available in the `docs/` folder:
- [Backend Architecture](docs/BACKEND_ARCHITECTURE.md)
- [Database Schema](docs/DATABASE_SCHEMA.md)
- [API Contract](docs/API_CONTRACT.md)
- [Security Architecture](docs/SECURITY_ARCHITECTURE.md)
- [Provenance Engine](docs/PROVENANCE_ENGINE.md)
- [External Integrations](docs/EXTERNAL_INTEGRATIONS.md)
- [Testing Guide](docs/TESTING_GUIDE.md)
- [Deployment Guide](docs/DEPLOYMENT_GUIDE.md)
- [Frontend Integration Guide](docs/FRONTEND_INTEGRATION_GUIDE.md)
- [AI Engine Contract](docs/AI_ENGINE_CONTRACT.md)
- [Research Engine Contract](docs/RESEARCH_ENGINE_CONTRACT.md)
