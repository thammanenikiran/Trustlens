# TrustLens – AI-Powered Multimodal Digital Content Authentication and Provenance Verification System

```
  ████████╗██████╗ ██╗   ██╗███████╗████████╗██╗     ███████╗███╗   ██╗███████╗
  ╚══██╔══╝██╔══██╗██║   ██║██╔════╝╚══██╔══╝██║     ██╔════╝████╗  ██║██╔════╝
     ██║   ██████╔╝██║   ██║███████╗   ██║   ██║     █████╗  ██╔██╗ ██║███████╗
     ██║   ██╔══██╗██║   ██║╚════██║   ██║   ██║     ██╔══╝  ██║╚██╗██║╚════██║
     ██║   ██║  ██║╚██████╔╝███████║   ██║   ███████╗███████╗██║ ╚████║███████║
     ╚═╝   ╚═╝  ╚═╝ ╚═════╝ ╚══════╝   ╚═╝   ╚══════╝╚══════╝╚═╝  ╚═══╝╚══════╝
```

[![Java](https://img.shields.io/badge/Java-21%20LTS-ED8B00?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.5-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Python](https://img.shields.io/badge/Python-3.11+-3776AB?logo=python&logoColor=white)](https://www.python.org/)
[![FastAPI](https://img.shields.io/badge/FastAPI-0.110+-009688?logo=fastapi&logoColor=white)](https://fastapi.tiangolo.com/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0+-4479A1?logo=mysql&logoColor=white)](https://www.mysql.com/)
[![Flyway](https://img.shields.io/badge/Flyway-10.x-CC0200?logo=flyway&logoColor=white)](https://flywaydb.org/)
[![Node.js](https://img.shields.io/badge/Node.js-18+-339933?logo=nodedotjs&logoColor=white)](https://nodejs.org/)
[![Architecture](https://img.shields.io/badge/Architecture-Modular%20Monorepo-blue)](#system-architecture)

> **Core Research Philosophy:** *Provenance Not Detection*  
> **Tagline:** *Trace the Origin. Verify the Evidence. Establish Trust.*

---

## Table of Contents

1. [Executive Summary](#1-executive-summary)
2. [Platform Identity & Research Principle](#2-platform-identity--research-principle)
3. [Core Capabilities & Portal Structure](#3-core-capabilities--portal-structure)
4. [System Architecture](#4-system-architecture)
5. [Technology Stack](#5-technology-stack)
6. [Repository Structure](#6-repository-structure)
7. [Prerequisites & System Requirements](#7-prerequisites--system-requirements)
8. [Database Setup & Automated Migrations](#8-database-setup--automated-migrations)
9. [Environment Configuration Reference](#9-environment-configuration-reference)
10. [Step-by-Step Installation & Service Startup](#10-step-by-step-installation--service-startup)
11. [Forensic Accuracy Limitations & Machine Learning Roadmap](#11-forensic-accuracy-limitations--machine-learning-roadmap)
12. [Verification & Testing Guide](#12-verification--testing-guide)
13. [Security Architecture & Zero-Mock Policy](#13-security-architecture--zero-mock-policy)
14. [Contributing & License](#14-contributing--license)

---

## 1. Executive Summary

**TrustLens** is an enterprise-grade digital content authentication, media forensic analysis, reverse internet source discovery, and cryptographic provenance verification platform. 

In an era saturated by generative AI synthesis, manipulated credentials, and disinformation campaigns, TrustLens provides cybersecurity analysts, academic registrars, fraud investigators, and enterprise compliance teams with verifiable mathematical, structural, and institutional evidence regarding digital assets.

TrustLens is architected as a modular monorepo containing four production-ready components:
1. **TrustLens Web Client (`trustlens_frontend`)**: Native ES module web portal and Node.js reverse proxy running on port `3000`.
2. **Core SaaS Backend (`trustlens_backend`)**: Spring Boot 3.3.5 and Java 21 enterprise service running on port `8080`.
3. **AI Forensic Engine (`trustlens-ai-engine`)**: Python FastAPI CPU-optimized microservice running on port `8001`.
4. **Intelligent Research Engine (`trustlens-research-engine`)**: Python FastAPI reverse web and media discovery microservice running on port `8002`.

---

## 2. Platform Identity & Research Principle

### *Provenance Not Detection*

Conventional forensic solutions rely on black-box probabilistic deepfake classifiers that assign arbitrary confidence scores (e.g., *"87% probability of AI generation"*). Such scores are fragile, unexplainable in judicial or compliance proceedings, and continuously rendered obsolete by adversarial model evolutions.

TrustLens rejects probabilistic guesswork in favor of **Verifiable Provenance**:
- **Cryptographic Ground Truth**: Digital signatures (CMS/PKCS#7 X.509 certificates), SHA-256 cryptographic digests, and perceptual hashing (pHash/dHash).
- **Physical & Structural Consistency**: Error Level Analysis (ELA) compression differentials, copy-move clone localization, and font baseline anomalies.
- **Institutional Trust Anchors**: Direct registrar verification mechanisms, authorized credential revocation ledgers, and institutional integrations (DigiLocker, NAD).
- **Directed Lineage Graphs**: Tamper-evident provenance chains tracking inception, transformation, editing milestones, and cryptographic validations.

---

## 3. Core Capabilities & Portal Structure

### Multimodal Inspection Workspaces
- **Image Forensic Workspace**: EXIF metadata extraction, copy-move clone detection via ORB keypoint clustering, Error Level Analysis (ELA) resave differential maps, Laplacian noise variance analysis, and perceptual hashing.
- **Video Investigation Workspace**: Temporal consistency analysis, OpenCV scene cut detection, duplicate frame discovery, keyframe gallery generation, and suspicious timestamp indexing.
- **Document Verification Workspace**: Academic marksheet and credential inspection, PyMuPDF vector/font baseline integrity parsing, layout tampering detection, embedded object extraction, digital signature validation, and QR code payload verification.
- **Reference Comparison Workspace**: Split-slider synchronized visual comparison and structural diff analysis between suspected files and authentic master references.
- **Internet Source Discovery**: Multi-index reverse search dispatcher querying external indices (Brave Search, Google Cloud Vision) with mandatory PII redaction and explicit user consent.
- **Provenance Graph Explorer**: Interactive Cytoscape.js directed acyclic graph (DAG) tracing assets from inception across revisions, verification checks, and institutional sign-offs.

### Four Dedicated Enterprise Portals
1. **Public Portal (`trustlens_frontend/index.html`, `pages/public/*`)**: Public document verifier, SaaS overview, educational pipeline breakdown, and contact channels.
2. **Investigator Workspace (`trustlens_frontend/pages/user/*`)**: Unified case launcher, multimodal workspaces, provenance graph explorer, report generation, and investigation history.
3. **Issuer Registrar Portal (`trustlens_frontend/pages/issuer/*`)**: Institutional credential registration, bulk CSV ingestion, credential revocation management, and verification request processing.
4. **Enterprise Admin Governance (`trustlens_frontend/pages/admin/*`)**: System telemetry, audit log ledger, user RBAC controls, issuer accreditation approvals, and AI microservice health monitors.

---

## 4. System Architecture

```
                                  +---------------------------------------+
                                  |         TrustLens Web Client          |
                                  |  HTML5 / Vanilla ES Modules / CSS3    |
                                  |         Node.js Reverse Proxy         |
                                  |              (Port 3000)              |
                                  +---------------------------------------+
                                                     |
                                   HTTP / REST API   | Cookies (HttpOnly/SameSite)
                                   Proxy Pass /api   | CSRF Protection (XSRF)
                                                     v
+---------------------------------------------------------------------------------------------------+
|                                TrustLens Core Backend (Port 8080)                                 |
|                                     Java 21 / Spring Boot 3.3.5                                   |
|                                                                                                   |
|  [Security & RBAC]   [Asset Lifecycle]   [Provenance Engine]   [Verification Engine]   [Audit Log]|
|   Spring Security        Local / S3        Tamper-Evident DAG    PDFBox / BC / ZXing    Immutable |
+---------------------------------------------------------------------------------------------------+
       |                            |                                   |
       | JDBC / JPA (Flyway)        | Multipart / REST                  | Multipart / REST
       v                            v                                   v
+---------------+      +---------------------------+      +---------------------------+
|  MySQL 8.0+   |      |  AI Forensic Microservice |      | Research & Source Engine  |
|  (Port 3306)  |      |   Python 3.11 / FastAPI   |      |   Python 3.11 / FastAPI   |
|  trustlens_db |      |        (Port 8001)        |      |        (Port 8002)        |
+---------------+      +---------------------------+      +---------------------------+
                       | - ELA Heatmap Analyzer    |      | - Brave Search Dispatcher |
                       | - Copy-Move Feature Match |      | - Google Vision Connector |
                       | - Video Scene Cut Analyzer|      | - PII Guardrail Filter    |
                       | - Document Font Inspector |      | - SSRF Hardened Fetcher   |
                       +---------------------------+      +---------------------------+
```

---

## 5. Technology Stack

| Domain | Technology | Purpose |
|---|---|---|
| **Frontend Runtime** | Node.js (Built-in `http`, `fs`, `path`) | Static file server and secure reverse proxy (`server.js`) |
| **Frontend UI Core** | HTML5, CSS3 Tokens, Vanilla JavaScript (ES6 Modules) | Zero-build frontend without heavy bundlers or node_modules |
| **UI Components & Charts** | Bootstrap 5 (grid), Lucide Icons, Chart.js, Cytoscape.js | High-fidelity responsive dashboards and provenance DAGs |
| **Backend Framework** | Spring Boot 3.3.5 / Java 21 LTS | REST API, security, async jobs, business logic |
| **Database & Migration** | MySQL 8.0+ / Flyway 10.x | Relational persistence, automated versioned schema migrations |
| **Document & Crypto Inspection** | Apache PDFBox 3.0.3, Bouncy Castle 1.78.1, ZXing 3.5.3 | Cryptographic CMS signatures, X.509 certs, QR decoding |
| **File Type Detection** | Apache Tika 2.9.2 | Magic byte inspection and MIME-type sanitization |
| **AI Forensic Microservice** | Python 3.11+, FastAPI, Uvicorn | High-performance CPU-optimized computer vision microservice |
| **Image & Video Processing** | OpenCV (`opencv-python-headless`), Pillow, NumPy | ELA computation, ORB copy-move clustering, video cuts |
| **Document & Hashing** | PyMuPDF (`fitz`), ImageHash, Cryptography | Document font/object inspection, perceptual hashing |
| **Research Microservice** | Python 3.11+, FastAPI, HTTPX, BeautifulSoup4 | Reverse image/text search, earliest discovery indexing |
| **Text Matching & Security** | RapidFuzz, PyPDF, SSRF-Hardened IP validators | Token matching, PII pattern filtering, anti-SSRF checks |

---

## 6. Repository Structure

```
TrustLens/
├── .env.example                         # Master unified environment configuration template
├── .gitignore                           # Comprehensive root gitignore (Java, Python, Node, OS)
├── README.md                            # Complete monorepo documentation
├── trustlens_frontend/                  # Component 1: Web Frontend Portal & Reverse Proxy
│   ├── .env.example                     # Frontend server environment template
│   ├── .gitignore                       # Frontend-specific exclusions
│   ├── index.html                       # Public landing page and verifier
│   ├── package.json                     # Node.js project metadata
│   ├── server.js                        # Built-in zero-dependency proxy server (Port 3000)
│   ├── test_e2e.js                      # Automated End-to-End Node.js test workflow
│   ├── test_e2e_workflow.py             # Automated End-to-End Python test workflow
│   ├── assets/                          # SVG logos, illustrations, icons
│   ├── css/                             # Modular styling, variables, layout, components
│   ├── js/                              # ES modules: core, config, services, components
│   ├── pages/                           # 32 application pages across 4 portal roles
│   └── docs/                            # Frontend architecture, API contract, inventory
├── trustlens_backend/                   # Component 2: Java Spring Boot Enterprise SaaS
│   ├── .env.example                     # Backend environment configuration template
│   ├── .gitignore                       # Backend-specific exclusions
│   ├── mvnw / mvnw.cmd                  # Maven wrappers (Linux / macOS / Windows)
│   ├── pom.xml                          # Maven build dependencies and plugin config
│   ├── trustlens-api-collection.json    # Ready-to-import Postman API collection
│   ├── trustlens-api-environment.json   # Postman environment definition
│   ├── data/storage/                    # Local asset storage directory (contains .gitkeep)
│   ├── docs/                            # Deep-dive backend, DB schema, security docs
│   └── src/
│       ├── main/java/com/trustlens/     # Java 21 architecture (Admin, Asset, Auth, Audit, etc.)
│       ├── main/resources/
│       │   ├── application.yml          # Master configuration
│       │   ├── application-dev.yml      # Local development profile
│       │   ├── application-prod.yml     # Hardened production profile
│       │   └── db/migration/            # Flyway V1 through V6 versioned SQL migrations
│       └── test/                        # JUnit 5, Mockito, integration suites, test media
├── trustlens-ai-engine/                 # Component 3: Python AI Forensic Engine
│   ├── .env.example                     # AI Engine environment configuration template
│   ├── .gitignore                       # AI Engine exclusions
│   ├── requirements.txt                 # Pinned Python package dependencies
│   ├── app/
│   │   ├── main.py                      # FastAPI entry point & CORS configuration
│   │   ├── analyzers/                   # Image (ELA, copy-move), Video, Document analyzers
│   │   ├── api/                         # Routes for health, analyze, verify, and compare
│   │   ├── core/                        # Settings, security tokens, safe logging
│   │   ├── schemas/                     # Pydantic forensic request/response models
│   │   ├── services/                    # Report generator, hash service, orchestrator
│   │   └── utils/                       # File utils, imaging math, Laplacian filters
│   ├── models/                          # Storage directory for future ML weights (.gitkeep)
│   └── tests/                           # Pytest test suite with dynamic media fixtures
└── trustlens-research-engine/           # Component 4: Python Research & Provenance Engine
    ├── .env.example                     # Research engine environment configuration template
    ├── .gitignore                       # Research engine exclusions
    ├── requirements.txt                 # Pinned Python dependencies
    ├── app/
    │   ├── main.py                      # FastAPI microservice entry point
    │   ├── api/                         # Research endpoints (text, image, video, document)
    │   ├── core/                        # Configuration, security tokens, SSRF protection
    │   ├── providers/                   # Brave Search and Google Cloud Vision providers
    │   ├── schemas/                     # Pydantic research models
    │   ├── services/                    # Web research, document matching, evidence evaluation
    │   └── utils/                       # Hashing, perceptual matching, PII scrubbers
    ├── scripts/                         # Live verification scripts
    └── tests/                           # Pytest validation suite
```

---

## 7. Prerequisites & System Requirements

Before running the application, ensure your workstation has the following installed:

1. **Java Development Kit (JDK)**: Java 21 LTS or higher (verified on OpenJDK 21 and 25).
2. **Apache Maven**: 3.9+ (or use the included `mvnw.cmd` / `./mvnw`).
3. **Python**: Python 3.11 or higher (64-bit recommended).
4. **Node.js**: Node.js 18.x or 20.x+ (used for the zero-dependency frontend proxy).
5. **MySQL Server**: 8.0 or higher.
6. **Git**: 2.30+ for version control.

---

## 8. Database Setup & Automated Migrations

### 1. Create the MySQL Database
Log in to MySQL as `root` (or an administrative user) and create the database:

```sql
CREATE DATABASE IF NOT EXISTS trustlens_db 
CHARACTER SET utf8mb4 
COLLATE utf8mb4_unicode_ci;

-- Optional: Create a dedicated user for TrustLens
CREATE USER IF NOT EXISTS 'trustlens_user'@'localhost' IDENTIFIED BY 'StrongPassword!2026';
GRANT ALL PRIVILEGES ON trustlens_db.* TO 'trustlens_user'@'localhost';
FLUSH PRIVILEGES;
```

### 2. Automated Schema Migrations (Flyway)
TrustLens uses **Flyway** for database migrations. You **do not need to manually run SQL scripts**. When the Spring Boot application boots, Flyway automatically inspects the database and applies all migrations in order:

- `V1__init_security_and_users.sql`: Roles (`ROLE_USER`, `ROLE_ISSUER`, `ROLE_ADMIN`), Users, Sessions, and Security Audit Events.
- `V2__init_organizations_and_issuers.sql`: Organizations, Issuer Accreditations, and Verification Requests.
- `V3__init_storage_and_assets.sql`: Digital Assets, Asset Versions, File Metadata, and Storage Records.
- `V4__init_investigations_and_jobs.sql`: Investigation Cases, Forensic Workflows, and Evidence Records.
- `V5__init_trusted_registry_and_provenance.sql`: Authoritative Registry, Provenance DAG Nodes & Edges, and Hash Indexes.
- `V6__init_reports_notifications_audit.sql`: Investigation Reports, System Notifications, and Service Integration Configs.

---

## 9. Environment Configuration Reference

The repository provides safe configuration templates (`.env.example`) at the root and inside each component.

### Master Environment Configuration Matrix

| Variable | Component | Default | Description |
|---|---|---|---|
| `SERVER_PORT` | Backend | `8080` | Spring Boot HTTP server port |
| `SPRING_PROFILES_ACTIVE` | Backend | `dev` | Profile (`dev`, `test`, `prod`) |
| `DB_HOST` | Backend | `localhost` | MySQL database host |
| `DB_PORT` | Backend | `3306` | MySQL database port |
| `DB_NAME` | Backend | `trustlens_db` | MySQL database schema name |
| `DB_USERNAME` | Backend | `root` | MySQL database username |
| `DB_PASSWORD` | Backend | *(Required)* | MySQL database password |
| `STORAGE_TYPE` | Backend | `local` | Storage driver (`local` or `s3`) |
| `STORAGE_LOCAL_ROOT` | Backend | `./data/storage` | Local directory for uploaded assets |
| `ADMIN_PROVISION_EMAIL` | Backend | *(Optional)* | Email for initial administrator bootstrapping |
| `ADMIN_PROVISION_PASSWORD` | Backend | *(Optional)* | Strong password for initial administrator |
| `AI_ENGINE_ENABLED` | Backend | `true` | Enable integration with AI forensic microservice |
| `AI_ENGINE_URL` | Backend | `http://127.0.0.1:8001`| Base URL of Python AI forensic engine |
| `RESEARCH_ENGINE_ENABLED` | Backend | `true` | Enable integration with research engine |
| `RESEARCH_ENGINE_URL` | Backend | `http://127.0.0.1:8002`| Base URL of Python research engine |
| `HOST` / `PORT` | AI Engine | `127.0.0.1:8001` | Host and port for AI Forensic Engine |
| `INTERNAL_API_KEY` | AI Engine | *(Empty/Optional)*| Shared secret for internal backend communication |
| `RESEARCH_HOST` / `PORT` | Research Engine | `127.0.0.1:8002` | Host and port for Research Engine |
| `INTERNAL_SERVICE_TOKEN` | Research Engine | *(Empty/Optional)*| Shared secret for internal backend communication |
| `BRAVE_SEARCH_API_KEY` | Research Engine | *(Optional)* | Brave Search API key for reverse web search |
| `GOOGLE_APPLICATION_CREDENTIALS` | Research Engine | *(Optional)* | Path to Google Cloud Service Account JSON |
| `PORT` | Frontend | `3000` | Frontend web server port |
| `BACKEND_URL` | Frontend | `http://localhost:8080`| Spring Boot backend URL for reverse proxying |

---

## 10. Step-by-Step Installation & Service Startup

To run the complete TrustLens ecosystem on your local machine, open four terminal windows or tabs and follow the steps below.

### Service 1: Python AI Forensic Engine (Port 8001)

```powershell
# Navigate to the AI engine directory
cd trustlens-ai-engine

# Create virtual environment
python -m venv .venv

# Activate virtual environment
# Windows PowerShell:
.\.venv\Scripts\Activate.ps1
# Linux / macOS:
# source .venv/bin/activate

# Install required forensic dependencies
pip install --upgrade pip
pip install -r requirements.txt

# Start the AI Forensic Microservice
uvicorn app.main:app --host 127.0.0.1 --port 8001
```
*Health check:* Visit [http://127.0.0.1:8001/health](http://127.0.0.1:8001/health) (returns `{"status":"HEALTHY"}`).

---

### Service 2: Python Research Engine (Port 8002)

```powershell
# Navigate to the research engine directory
cd trustlens-research-engine

# Create virtual environment
python -m venv .venv

# Activate virtual environment
# Windows PowerShell:
.\.venv\Scripts\Activate.ps1
# Linux / macOS:
# source .venv/bin/activate

# Install required research dependencies
pip install --upgrade pip
pip install -r requirements.txt

# Start the Research Microservice
uvicorn app.main:app --host 127.0.0.1 --port 8002
```
*Health check:* Visit [http://127.0.0.1:8002/health](http://127.0.0.1:8002/health) (returns `{"status":"HEALTHY"}`).

---

### Service 3: Java Spring Boot Backend (Port 8080)

Ensure MySQL is running and `trustlens_db` exists. Provide your MySQL password via environment variable:

```powershell
# Navigate to the backend directory
cd trustlens_backend

# Set your local MySQL password and initial admin credentials in PowerShell:
$env:DB_PASSWORD="your_mysql_password"
$env:ADMIN_PROVISION_EMAIL="admin@trustlens.internal"
$env:ADMIN_PROVISION_PASSWORD="ChangeThisStrongAdminPassword!2026"

# Run with Maven Wrapper (dev profile active by default):
.\mvnw.cmd spring-boot:run

# On Linux / macOS:
# export DB_PASSWORD="your_mysql_password"
# export ADMIN_PROVISION_EMAIL="admin@trustlens.internal"
# export ADMIN_PROVISION_PASSWORD="ChangeThisStrongAdminPassword!2026"
# ./mvnw spring-boot:run
```
*Health & API Docs:*
- Swagger UI: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- Actuator Health: [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)

---

### Service 4: TrustLens Frontend (Port 3000)

The TrustLens frontend uses standard ES modules and native Node.js APIs. It requires zero compilation or external npm packages:

```powershell
# Navigate to the frontend directory
cd trustlens_frontend

# Start the native reverse proxy and web server:
node server.js
```

Open your browser and navigate to:
```
http://localhost:3000/
```
All API calls (`/api/v1/*`), Swagger UI (`/swagger-ui/*`), and OpenAPI docs (`/v3/api-docs`) are automatically proxied to the backend at `http://localhost:8080`.

---

## 11. Forensic Accuracy Limitations & Machine Learning Roadmap

TrustLens takes an evidence-backed stance: **every forensic algorithm has specific operational boundary conditions and physical limitations**. Transparency regarding algorithm limitations is critical for forensic credibility.

### Current Algorithmic Forensic Capabilities & Limitations

#### 1. Error Level Analysis (ELA)
- **Mechanism**: Re-compresses candidate images at a baseline JPEG quality level (90–95%) and evaluates pixel differential magnitudes across 8x8 DCT grid blocks.
- **Accuracy Strengths**: Extremely reliable for detecting unsaved copy-paste insertions, localized brush edits, and high-frequency splice boundaries on high-quality originals.
- **Physical Limitations**:
  - *Social Media Transcoding*: Re-uploading an image to platforms like WhatsApp, Facebook, or Twitter subjects it to lossy re-compression, which flattens compression artifacts across the entire image and can obscure subtle ELA indicators.
  - *Uniform Color Surfaces*: Flat monochromatic areas (e.g., clear blue skies or studio backdrops) naturally yield low error levels that may mimic tampered regions.

#### 2. Copy-Move Forgery Detection (ORB Keypoint Clustering)
- **Mechanism**: Extracts Oriented FAST and Rotated BRIEF (ORB) feature vectors, computes pairwise Hamming distance matches, and groups matching pairs using spatial Euclidean distance thresholds.
- **Accuracy Strengths**: Fast, CPU-friendly identification of duplicated elements (e.g., cloned crowds, duplicated timestamps, covered vehicles).
- **Physical Limitations**:
  - *Natural Repetitive Patterns*: Foliage, brick walls, carpet weaves, or repeating architectural windows can generate false positive keypoint correspondences.
  - *Non-Linear Geometric Distortions*: Severe rotation combined with scaling or perspective warping reduces keypoint descriptor match confidence.

#### 3. Noise Variance Inconsistency (Laplacian Filter)
- **Mechanism**: Evaluates localized high-frequency spatial noise across segmented image patches using Laplacian convolution kernels.
- **Accuracy Strengths**: Identifies composite images where elements photographed under different ISO or lighting conditions are spliced together.
- **Physical Limitations**:
  - Aggressive bilateral filtering, edge-preserving denoising, or computational HDR blending can artificially alter natural noise profiles.

#### 4. Document Baseline & Structure Inspection (PyMuPDF)
- **Mechanism**: Inspects PDF object tables, font dictionaries, character baseline alignments, vector bounding boxes, and embedded image transforms.
- **Accuracy Strengths**: Identifies altered dates, swapped names, modified amounts, and invisible OCR layers in native digital PDFs.
- **Physical Limitations**:
  - *Flattened Scans*: When a forged document is printed and re-scanned as a flat raster image, vector font metadata is lost. In this scenario, TrustLens relies on image forensics and OCR character analysis.

---

### Machine Learning Model Training Roadmap

While TrustLens currently emphasizes deterministic, explainable mathematical algorithms, a dedicated Machine Learning pipeline is established for integration into the `trustlens-ai-engine/models/` directory:

```
+---------------------------------------------------------------------------------------------------+
|                            TrustLens Future ML Model Training Pipeline                            |
+---------------------------------------------------------------------------------------------------+
|                                                                                                   |
|  1. Deepfake Video Detection        2. Synthetic Image Attribution    3. Neural Document Tampering|
|  - Spatio-temporal Transformer      - Frequency Domain DCT CNN        - LayoutLMv3 + DocTr        |
|  - EfficientNet-B4 + GRU Temporal   - DIRE (Diffusion Reconstruction) - Character Bounding Patch  |
|  - FaceForensics++ / Celeb-DF       - Midjourney / SDXL / Flux Evals  - Invoices / Transcripts    |
|                                                                                                   |
|  Target Serving Architecture:                                                                     |
|  - ONNX Runtime / TensorRT CPU & GPU inference                                                    |
|  - Model versioning via DVC / MLflow with cryptographic SHA-256 model weight validation           |
+---------------------------------------------------------------------------------------------------+
```

1. **Deepfake Video Temporal Transformers**:
   - Training spatio-temporal video models (ViViT and EfficientNet-B4 + GRU) to inspect inter-frame facial landmark micro-jitter and audio-visual lip synchronization.
   - Benchmark datasets: FaceForensics++, Celeb-DF v2, and the Deepfake Detection Challenge (DFDC).

2. **Diffusion Reconstruction Error (DIRE) for Generative Images**:
   - Integrating reverse-diffusion reconstruction models to compute error residuals between input images and diffusion approximations, isolating artifacts specific to Midjourney, DALL-E 3, Stable Diffusion XL, and Flux.

3. **Multi-Modal Document Tampering Networks (LayoutLMv3)**:
   - Fine-tuning vision-language models on manipulated financial invoices, altered academic marksheets, and identity cards to detect font weight discrepancies and microscopic layout alignment anomalies.

4. **Model Serving Architecture**:
   - Transitioning from pure NumPy/OpenCV inference to containerized **ONNX Runtime** and **NVIDIA Triton Inference Server** support, enabling sub-50ms execution on GPU-accelerated clusters while maintaining full CPU fallback for local deployments.

---

## 12. Verification & Testing Guide

TrustLens includes automated test suites across all components to ensure robustness.

### 1. Spring Boot Backend Tests
Runs unit tests, security tests, and in-memory H2 database integration tests:
```powershell
cd trustlens_backend
.\mvnw.cmd test
```

### 2. Python AI Forensic Engine Tests
Executes 11 automated test cases verifying ELA, copy-move detection, document analysis, and hash integrity with dynamically generated test media:
```powershell
cd trustlens-ai-engine
.\.venv\Scripts\Activate.ps1
pytest tests/ -v
```

### 3. Python Research Engine Tests
Executes test suites validating SSRF protection, perceptual hashing, evidence evaluation, and API contract compliance:
```powershell
cd trustlens-research-engine
.\.venv\Scripts\Activate.ps1
pytest tests/ -v
```

### 4. End-to-End System Integration Tests
With all services running, execute the full automated end-to-end workflow (authenticates, uploads assets, launches multimodal investigations, verifies provenance DAGs):
```powershell
cd trustlens_frontend

# Option A: Node.js E2E Test Suite
node test_e2e.js

# Option B: Python E2E Test Suite
python test_e2e_workflow.py
```

---

## 13. Security Architecture & Zero-Mock Policy

### Zero-Mock Policy
TrustLens strictly enforces an honest, enterprise-grade data policy:
- **No Fabricated Data**: Zero dummy users, fabricated confidence percentages, simulated search results, or fake citation links.
- **Transparent Empty States**: If an external provider (e.g., Brave Search, DigiLocker) is unconfigured, the system explicitly reports `unconfigured` or `missing_credentials` and falls back to local mathematical verification.
- **Session Security**: Session tokens are held in `HttpOnly`, `SameSite=Lax` (or `Strict` in prod) cookies with anti-CSRF token synchronization. No tokens are stored in `localStorage`.

### SSRF Protection
The Research Engine enforces strict Server-Side Request Forgery (SSRF) hardening. It blocks:
- Loopback addresses (`127.0.0.0/8`, `::1`)
- Private RFC 1918 networks (`10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`)
- Link-local and multicast networks (`169.254.0.0/16`, `224.0.0.0/4`)
- Cloud instance metadata endpoints (`169.254.169.254`)
- Non-HTTP protocols (`file://`, `gopher://`, `ftp://`)

---

## 14. Contributing & License

### Preparing Changes for GitHub
1. Never commit `.env` files or real API keys.
2. Ensure all tests pass across backend and Python microservices.
3. Keep media fixtures minimal and avoid committing large binary files to git.
4. Verify changes against the root `.gitignore`.

### License
Copyright © 2026 TrustLens Project. All rights reserved.  
Proprietary and confidential enterprise software.
