<div align="center">

<img src="./Pharma-Guard/assets/branding/pharmaguard-banner.svg" alt="PharmaGuard AI banner" width="100%" />

# PHARMA-GUARD

### AI-Powered Pharmaceutical Safety, Pharmacovigilance & Medicine Intelligence Platform

[![Java](https://img.shields.io/badge/Java-21-1f6feb?style=for-the-badge&logo=openjdk&logoColor=white)](./Pharma-Guard/backend)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-2ea44f?style=for-the-badge&logo=springboot&logoColor=white)](./Pharma-Guard/backend)
[![FastAPI](https://img.shields.io/badge/FastAPI-AI%20Engine-009688?style=for-the-badge&logo=fastapi&logoColor=white)](./Pharma-Guard/ai-engine)
[![React](https://img.shields.io/badge/React-18-0ea5e9?style=for-the-badge&logo=react&logoColor=white)](./Pharma-Guard/frontend)
[![TypeScript](https://img.shields.io/badge/TypeScript-5-3178c6?style=for-the-badge&logo=typescript&logoColor=white)](./Pharma-Guard/frontend)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-336791?style=for-the-badge&logo=postgresql&logoColor=white)](./Pharma-Guard/infra)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ed?style=for-the-badge&logo=docker&logoColor=white)](./Pharma-Guard/infra/docker-compose.yml)
[![License](https://img.shields.io/badge/License-MIT-d4a017?style=for-the-badge)](./Pharma-Guard/LICENSE)

**A premium, audit-ready platform for medicine safety operations, adverse-event case management, signal detection, batch traceability, drug-interaction screening, and AI-assisted pharmacovigilance decision support.**

[Open the Application Folder](./Pharma-Guard/) · [Technical Manual](./Pharma-Guard/README.md) · [Architecture](./Pharma-Guard/docs/SYSTEM_ARCHITECTURE.md) · [API Docs](./Pharma-Guard/docs/API_DOCUMENTATION.md) · [Deployment](./Pharma-Guard/docs/DEPLOYMENT.md)

</div>

---

## Why this repository is structured this way

This GitHub repository intentionally keeps the **complete runnable application inside a dedicated folder**:

```text
PHARMA-GUARD/
├── README.md                  # GitHub landing page (this file)
└── Pharma-Guard/              # Complete application
    ├── frontend/
    ├── backend/
    ├── ai-engine/
    ├── docs/
    ├── infra/
    ├── scripts/
    └── ...
```

This keeps the repository presentation clean while preserving the full project as a self-contained product unit.

---

## Project Overview

**PharmaGuard AI** (PHARMA-GUARD) is a full-stack pharmaceutical safety platform built to help pharmacovigilance and quality teams manage medicine safety data with traceability, role-based control, and transparent AI assistance.

It brings together the workflows that matter in drug-safety operations:

- **Medicine/product catalog** with version history and controlled documents.
- **Safety case (ICSR-style) intake** with adverse events, assessments, review workflow, and follow-up.
- **AI decision support** for adverse-event classification, case summarization, report prioritization, and duplicate screening.
- **Signal detection** using PRR and chi-square screening with human review.
- **Batch traceability** from manufacturing through movement, inspection, and recall.
- **Drug interaction checking** with evidence-aware warnings.
- **Regulatory reporting** with controlled status transitions.
- **Audit trail & RBAC** for governance and accountability.

> **Important safety boundary:** PharmaGuard AI provides decision support only. It does **not** provide confirmed medical conclusions, clinical diagnosis, causality determination, or regulatory approval. Qualified human review is required before any action.

---

## Problem Statement

Pharmaceutical safety teams often work across fragmented tools: spreadsheets for cases, disconnected batch records, manual signal checks, and slow reporting handoffs. This creates risk:

- delayed identification of safety signals,
- weak traceability during recalls,
- inconsistent review decisions,
- poor audit readiness,
- and unsafe over-reliance on untraceable AI outputs.

PHARMA-GUARD addresses this by unifying medicine safety workflows in one role-aware, auditable platform with transparent AI assistance.

---

## Vision

Build a futuristic, trustworthy pharmaceutical intelligence workspace where humans remain in control, every safety-critical action is traceable, and AI accelerates review without replacing professional judgment.

## Objectives

- Centralize drug/product, case, signal, batch, interaction, and report operations.
- Enforce role-based access and auditability for sensitive workflows.
- Provide explainable, advisory AI outputs with model version/disclaimer metadata.
- Support end-to-end traceability for quality and recall actions.
- Deliver a premium, deployable developer-ready codebase.

---

## Key Capabilities

| Domain | Implemented capability | Value |
|---|---|---|
| Medicine Catalog | Drug CRUD, ingredients, manufacturers, versions, secure documents | Controlled product master data |
| Pharmacovigilance | Case intake, adverse events, assessments, review workflow, follow-up | Structured ICSR-style safety operations |
| AI Decision Support | Classify, summarize, prioritize, duplicate screen | Faster triage with human oversight |
| Signal Detection | PRR/chi-square analysis, signal queue, review status | Early safety signal visibility |
| Batch Traceability | Batches, movements, inspections, recalls, lineage timeline | Recall-ready quality control |
| Interaction Screening | Drug-pair check, severity/evidence records, warnings | Safer medication awareness |
| Regulatory Reporting | ICSR/PSUR/DSUR/NAP records, controlled transitions | Submission workflow discipline |
| Governance | JWT RBAC, audit log, rate limits, validation | Secure, auditable operations |

---

## Futuristic Pharmaceutical Intelligence Experience

<img src="./Pharma-Guard/assets/images/pharma-lab-illustration.svg" alt="Original anime-inspired futuristic pharmaceutical lab illustration" width="100%" />

<sub>Original anime-inspired illustration created for this project (no copyrighted characters). Visual concept only; not a clinical interface screenshot.</sub>

<img src="./Pharma-Guard/assets/screenshots/dashboard-preview.svg" alt="PharmaGuard AI dashboard design preview" width="100%" />

<sub>Original dashboard design preview (synthetic values). Live screenshots should be captured from a running instance.</sub>

### Design language
- **Midnight navy / deep medical blue** for clinical trust and focus.
- **Electric cyan / teal / emerald** for AI and safety intelligence signals.
- **Violet** for AI-assisted insights.
- **Amber/red** reserved for warnings and risk states.
- Premium dashboard cards, data visualization, and audit-ready workflow surfaces.

---

## System Architecture (Actual Implementation)

```mermaid
%%{init: {'theme':'base','themeVariables': {'primaryColor':'#11283d','primaryTextColor':'#eaf4ff','primaryBorderColor':'#2dd4bf','lineColor':'#7dd3fc','secondaryColor':'#1a1f3a','tertiaryColor':'#0b1220'}}}%%
flowchart LR
    U[Pharmacovigilance / Quality / Admin User] --> WEB[React + TypeScript Console]
    WEB -->|JWT Bearer /api| NGINX[Nginx / Vite Proxy]
    NGINX --> API[Spring Boot API\nAuth, RBAC, Validation, Audit]
    API --> DB[(PostgreSQL / H2 local)]
    API --> FS[(Secure Document Storage)]
    API --> AI[FastAPI AI Engine\nsklearn decision support]
    AI --> ART[(Model Artifacts\njoblib + metrics + model card)]
    API --> AUD[(Audit Log)]
```

## Medicine / Drug Safety Workflow

```mermaid
%%{init: {'theme':'base','themeVariables': {'primaryColor':'#11283d','primaryTextColor':'#eaf4ff','primaryBorderColor':'#f6d48a','lineColor':'#f6d48a'}}}%%
flowchart TD
    A[Register Drug & Batch] --> B[Capture Safety Case]
    B --> C[Add Adverse Events & Assessment]
    C --> D{AI Decision Support}
    D --> D1[Classify]
    D --> D2[Summarize]
    D --> D3[Prioritize]
    D --> D4[Duplicate Screen]
    D1 --> E[Human Review]
    D2 --> E
    D3 --> E
    D4 --> E
    E --> F[Signal Analysis PRR/Chi-square]
    F --> G[Regulatory Report Workflow]
    A --> H[Quality Inspection / Recall Traceability]
    E --> I[Audit Trail Recorded]
    G --> I
    H --> I
```

## AI/ML Pipeline (Implemented)

```mermaid
%%{init: {'theme':'base','themeVariables': {'primaryColor':'#13243a','primaryTextColor':'#eaf4ff','primaryBorderColor':'#a78bfa','lineColor':'#a78bfa'}}}%%
flowchart LR
    D[Synthetic adverse-event dataset] --> P[Preprocess / TF-IDF features]
    P --> T[Train sklearn classifier]
    T --> E[Evaluate & write metrics/model card]
    E --> S[Serve via FastAPI /v1 endpoints]
    S --> R[API receives advisory result + disclaimer + model version]
    R --> H[PV specialist reviews before action]
```

---

## Technology Stack

| Layer | Technology | Actual responsibility |
|---|---|---|
| Frontend | React 18, TypeScript 5, Vite 6 | Role-aware safety console, forms, tables, charts, workflow UI |
| Backend | Java 21, Spring Boot 3.3, Spring Security, JPA | REST API, JWT auth, RBAC, validation, audit, business workflows |
| AI Engine | Python, FastAPI, scikit-learn, pandas, joblib | Advisory classify/summarize/prioritize/duplicate/signal/trend endpoints |
| Database | PostgreSQL 16 (Docker), H2 (local/test) | Persistent operational data; local in-memory test/dev profile |
| Cache/Infra | Redis 7 (compose), in-memory rate limiting | Compose-ready cache/rate-limit infrastructure |
| Docs/API | Springdoc OpenAPI, Markdown, Mermaid | Swagger UI and project documentation |
| Deployment | Docker Compose, Nginx | Multi-service local deployment and SPA reverse proxy |

---

## Actual Module Status (honest)

| Capability | Status | Notes |
|---|---|---|
| Drug/product catalog + versions + documents | Implemented | CRUD, version snapshot, upload/download/delete |
| Safety case workflow | Implemented | Create/submit/review/close/follow-up + events/assessments |
| AI classify/summarize/prioritize/duplicate | Implemented | Advisory only; backend integrates with AI engine |
| Signal detection PRR/chi-square | Implemented | Analyze + persist + review |
| Batch/inspection/recall traceability | Implemented | End-to-end lineage exposed |
| Drug interaction checker/records | Implemented | Pair check + evidence/warnings + create |
| Regulatory report workflow | Implemented | Controlled transitions and version increment |
| JWT RBAC + audit | Implemented | Role-restricted endpoints and audit log |
| External real-world drug database integration | Not implemented | Demo/synthetic seeded data; no live external pharma API |
| Clinical diagnosis/dosage engine | Not implemented | Intentionally out of scope / unsafe to claim |

---

## Quick Start (Docker)

```bash
cd Pharma-Guard
cp .env.example .env   # Windows: Copy-Item .env.example .env
docker compose -f infra/docker-compose.yml up --build
```

| Service | URL |
|---|---|
| Web Console | http://localhost:18094 |
| API | http://localhost:18093/api |
| Swagger UI | http://localhost:18093/swagger-ui.html |
| Health | http://localhost:18093/actuator/health |

## Local Development

<details>
<summary><b>Backend (Spring Boot, local H2 profile)</b></summary>

```powershell
cd Pharma-Guard/backend
$env:MAVEN_OPTS="-Xmx512m"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```
</details>

<details>
<summary><b>AI Engine (FastAPI)</b></summary>

```powershell
cd Pharma-Guard/ai-engine
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
python -m uvicorn app.main:app --host 127.0.0.1 --port 8000
```
</details>

<details>
<summary><b>Frontend (Vite)</b></summary>

```powershell
cd Pharma-Guard/frontend
npm install
npm run dev
```
</details>

## Demo Accounts (synthetic local/demo only)

| Username | Role | Password |
|---|---|---|
| `admin` | Administrator | `PharmaGuard#2026` |
| `pv.specialist` | PV Specialist | `PharmaGuard#2026` |
| `quality.officer` | Quality Officer | `PharmaGuard#2026` |
| `researcher` | Researcher | `PharmaGuard#2026` |
| `auditor` | Auditor | `PharmaGuard#2026` |

---

## Documentation

| Document | Description |
|---|---|
| [Project Overview](./Pharma-Guard/docs/PROJECT_OVERVIEW.md) | Vision, scope, implemented capabilities |
| [System Architecture](./Pharma-Guard/docs/SYSTEM_ARCHITECTURE.md) | Components and communication |
| [Technical Architecture](./Pharma-Guard/docs/TECHNICAL_ARCHITECTURE.md) | Frontend/backend/AI/data details |
| [API Documentation](./Pharma-Guard/docs/API_DOCUMENTATION.md) | Real endpoints and payloads |
| [AI/ML Architecture](./Pharma-Guard/docs/AI_ML_ARCHITECTURE.md) | Model, pipeline, limitations |
| [Medicine Intelligence](./Pharma-Guard/docs/MEDICINE_INTELLIGENCE.md) | Product master and intelligence surfaces |
| [Drug Safety Analysis](./Pharma-Guard/docs/DRUG_SAFETY_ANALYSIS.md) | Safety workflows and checks |
| [Drug Interaction Workflow](./Pharma-Guard/docs/DRUG_INTERACTION_WORKFLOW.md) | Interaction screening and records |
| [Pharmaceutical Data](./Pharma-Guard/docs/PHARMACEUTICAL_DATA.md) | Data categories and governance |
| [Prescription Management](./Pharma-Guard/docs/PRESCRIPTION_MANAGEMENT.md) | Scope boundary (not implemented) |
| [Patient Safety](./Pharma-Guard/docs/PATIENT_SAFETY.md) | Privacy and safeguards |
| [Database Design](./Pharma-Guard/docs/DATABASE_DESIGN.md) | Entities and relationships |
| [Security & Privacy](./Pharma-Guard/docs/SECURITY_AND_PRIVACY.md) | Controls and hardening |
| [Deployment](./Pharma-Guard/docs/DEPLOYMENT.md) | Docker/local run instructions |
| [Testing](./Pharma-Guard/docs/TESTING.md) | Executed tests and results |
| [Troubleshooting](./Pharma-Guard/docs/TROUBLESHOOTING.md) | Common fixes |

---

## Security, Privacy & Medical Safety

- No real patient data is included; seeded data is synthetic/demo.
- Secrets must be supplied via environment variables (`.env.example` provided).
- Patient/reporter sensitive fields are encrypted at rest in the backend model layer.
- AI output is advisory and includes disclaimer/model metadata.
- The project does not claim clinical validation, regulatory approval, or medical advice.

## Author

**N J Bala Manikantan**  
GitHub: [Njbalamani](https://github.com/Njbalamani)

## License

This project is licensed under the MIT License. See [LICENSE](./Pharma-Guard/LICENSE).

Copyright (c) 2026 N J Bala Manikantan.
