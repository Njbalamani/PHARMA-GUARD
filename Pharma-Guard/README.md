<div align="center">

<img src="./assets/branding/pharmaguard-banner.svg" alt="PharmaGuard AI" width="100%" />

# PharmaGuard AI — Technical Manual

### Full-stack pharmaceutical safety, pharmacovigilance & medicine intelligence platform

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-2ea44f?style=flat-square)](./backend)
[![Java](https://img.shields.io/badge/Java-21-1f6feb?style=flat-square)](./backend)
[![FastAPI](https://img.shields.io/badge/FastAPI-AI%20Engine-009688?style=flat-square)](./ai-engine)
[![React](https://img.shields.io/badge/React-18-0ea5e9?style=flat-square)](./frontend)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-336791?style=flat-square)](./infra)
[![License MIT](https://img.shields.io/badge/License-MIT-d4a017?style=flat-square)](./LICENSE)

[Overview](#1-project-overview) · [Features](#4-feature-inventory) · [Architecture](#7-architecture) · [API](#9-api-reference) · [Setup](#13-local-development) · [Deployment](#15-deployment) · [Testing](#16-testing) · [Docs](./docs/)

</div>

---

> **Medical safety notice**
> PharmaGuard AI is a decision-support and workflow platform. It does **not** provide medical advice, confirmed causality assessment, diagnosis, dosage recommendations, or regulatory approval. All AI outputs are advisory and require qualified human review. All seeded data is synthetic and for demonstration only. Do not use this project to process real patient data without completing a formal security, privacy, and regulatory assessment.

---

## 1. Project Overview

PharmaGuard AI unifies fragmented pharmacovigilance and pharmaceutical quality workflows into one role-aware, auditable platform:

- a **drug/product master** with versions and controlled documents,
- a **safety case (ICSR-style) workflow** with adverse events and assessments,
- **AI decision support** (classify, summarize, prioritize, duplicate screening),
- **signal detection** with PRR and chi-square screening,
- **batch traceability** (movements, inspections, recalls),
- **drug interaction screening**,
- **regulatory report workflow**, and
- **JWT RBAC + audit trail**.

The application is intentionally organized as a self-contained folder inside the `PHARMA-GUARD` GitHub repository, with a landing README at the repository root.

## 2. Vision and Goals

| Goal | How this project addresses it |
|---|---|
| Reduce fragmented safety operations | One console across drugs, cases, signals, batches, interactions, reports |
| Keep humans in control | Advisory AI with disclaimer and model metadata; explicit review states |
| Make safety-critical actions traceable | Audit logging on sensitive operations; versioned reports |
| Enable recall readiness | Batch movement lineage, inspections, recall classifications |
| Provide a deployable reference platform | Docker Compose, local profiles, documented API |

## 3. Domain Scope

**In scope (implemented):** drug catalog, versions, documents; safety cases, adverse events, assessments, review/follow-up; advisory AI endpoints; signal analysis/review; batch/inspection/recall traceability; interaction check/records; regulatory reports; audit; analytics; authentication and RBAC.

**Explicitly out of scope / not implemented:** clinical diagnosis, dosage recommendation, prescription generation, patient management, allergy management, inventory management beyond batch records, live external pharma/regulatory database integrations, automated regulatory submission, and any claim of validated ML performance on real-world data.

## 4. Feature Inventory

| Area | Capability | Status |
|---|---|---|
| Catalog | Drug CRUD (list/detail/create/update), options endpoint | Implemented |
| Catalog | Drug versions and secure document upload/download/delete | Implemented |
| Catalog | Manufacturer and ingredient reference endpoints | Implemented |
| Safety cases | Case list/detail/create, adverse events, assessments | Implemented |
| Safety cases | Submit, start review, review decision, close, follow-up | Implemented |
| Safety cases | Sensitive patient/reporter read endpoints with RBAC | Implemented |
| AI support | Classify, summarize, prioritize, duplicate screen | Implemented (advisory) |
| Signals | PRR/chi-square analysis, list, status update | Implemented |
| Batches | Create/list/detail/status, movements, inspections, recalls | Implemented |
| Interactions | Pair check, list records, create record | Implemented |
| Reports | List, per-case list/create, controlled status transitions | Implemented |
| Governance | JWT auth, users, audit log, dashboard/trend analytics | Implemented |
| Integrations | External medicine databases / live data feeds | Not implemented |

## 5. Roles and Permissions

| Role | Typical access |
|---|---|
| `ADMIN` | Full operational administration, user management, audit |
| `PV_SPECIALIST` | Case intake, assessment, AI assistance, reports, signals |
| `QUALITY_OFFICER` | Batch operations, inspections, recalls |
| `RESEARCHER` | Read-oriented research and analytics access |
| `AUDITOR` | Read-oriented audit and oversight access |

Roles are enforced at the API layer with method security and reflected in the frontend navigation. Sensitive patient/reporter endpoints require elevated roles.

## 6. Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React 18, TypeScript 5, Vite 6, React Router 6, custom SVG charts/icons |
| Backend | Java 21, Spring Boot 3.3, Spring Security, Spring Data JPA, Bean Validation, Springdoc OpenAPI |
| AI Engine | Python 3, FastAPI, scikit-learn, pandas, joblib, pytest |
| Data | PostgreSQL 16 (Compose), H2 (local/test) |
| Infra | Docker, Docker Compose, Nginx, Redis (Compose-ready) |
| Tooling | Maven Wrapper, npm, PowerShell scripts |

## 7. Architecture

### 7.1 Component diagram

```mermaid
flowchart LR
    U[User] --> WEB[React Console]
    WEB -->|/api| API[Spring Boot API]
    API --> DB[(PostgreSQL / H2)]
    API --> DOC[(Document Storage)]
    API --> AI[FastAPI AI Engine]
    API --> AUD[(Audit Log)]
    AI --> MOD[(Model Artifacts)]
```

### 7.2 Request path

1. The React console authenticates via `POST /api/auth/login` and stores a JWT.
2. API calls include `Authorization: Bearer <token>`.
3. Spring Security validates the token and enforces role rules.
4. Controllers validate payloads, call services, and persist via JPA.
5. Sensitive actions write audit records.
6. AI-assisted endpoints call the FastAPI engine and return advisory results with metadata.

### 7.3 Repository layout

```text
Pharma-Guard/
├── backend/            # Spring Boot API
├── frontend/           # React + TypeScript console
├── ai-engine/          # FastAPI advisory AI service
├── infra/              # Docker Compose
├── docs/               # Deep documentation
├── assets/             # Brand, illustration, diagrams, previews
├── database/           # Data model documentation
├── integrations/       # Integration status and boundaries
├── medicine-intelligence/  # Domain documentation pointer
├── drug-safety/        # Safety workflow documentation pointer
├── tests/              # Test suite map by category
└── scripts/            # Smoke test and utilities
```

## 8. Data Model (High Level)

Core entities: `User`, `Drug`, `DrugVersion`, `DrugDocument`, `Manufacturer`, `Ingredient`, `SafetyCase`, `AdverseEvent`, `Assessment`, `Batch`, `BatchMovement`, `Inspection`, `Recall`, `Signal`, `DrugInteraction`, `RegulatoryReport`, `AuditLog`.

Relationships (simplified):

- A `Drug` has many `DrugVersion`, `DrugDocument`, `Batch`, and safety cases.
- A `SafetyCase` has many `AdverseEvent`, `Assessment`, `RegulatoryReport`, and follow-up entries.
- A `Batch` has many `BatchMovement`, `Inspection`, and `Recall`.
- `Signal` references analyzed drug/event patterns.
- `AuditLog` records actor, action, entity, and timestamp.

See [DATABASE_DESIGN.md](./docs/DATABASE_DESIGN.md) and [`database/`](./database/).

## 9. API Reference

Base path: `/api`. Interactive docs: `/swagger-ui.html` and `/v3/api-docs`.

### 9.1 Authentication

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/auth/login` | Authenticate and receive JWT |
| GET | `/api/auth/me` | Current user profile |
| GET | `/api/auth/users` | List users (admin) |
| POST | `/api/auth/users` | Create user (admin) |

### 9.2 Drugs and catalog

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/drugs` | List/filter drugs |
| GET | `/api/drugs/options` | Lightweight select options |
| GET | `/api/drugs/{id}` | Drug detail |
| POST | `/api/drugs` | Create drug |
| PUT | `/api/drugs/{id}` | Update drug |
| GET | `/api/drugs/{id}/versions` | Version history |
| GET | `/api/drugs/{id}/documents` | Document list |
| POST | `/api/drugs/{id}/documents` | Upload document (multipart) |
| GET | `/api/drugs/documents/{documentId}/download` | Download document |
| DELETE | `/api/drugs/documents/{documentId}` | Delete document |
| GET/POST | `/api/manufacturers` | List/create manufacturers |
| GET/POST | `/api/ingredients` | List/create ingredients |

### 9.3 Safety cases

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/cases` | List/filter cases |
| GET | `/api/cases/{id}` | Case detail |
| POST | `/api/cases` | Create case (DRAFT) |
| POST | `/api/cases/{id}/events` | Add adverse event |
| POST | `/api/cases/{id}/assessments` | Add assessment |
| POST | `/api/cases/{id}/submit` | Submit (requires ≥1 event) |
| POST | `/api/cases/{id}/start-review` | Move to under review |
| POST | `/api/cases/{id}/review` | Record review decision |
| POST | `/api/cases/{id}/close` | Close case |
| POST | `/api/cases/{id}/follow-up` | Add follow-up |
| GET | `/api/cases/{id}/patient` | Sensitive patient view |
| GET | `/api/cases/{id}/reporter` | Sensitive reporter view |
| GET | `/api/cases/{id}/reports` | Reports for case |
| POST | `/api/cases/{id}/ai/classify` | Advisory classification |
| POST | `/api/cases/{id}/ai/summarize` | Advisory summary |
| POST | `/api/cases/{id}/ai/prioritize` | Advisory prioritization |
| POST | `/api/cases/{id}/ai/duplicates` | Advisory duplicate screen |

### 9.4 Signals, batches, interactions, reports, analytics, audit

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/signals/analyze` | Run PRR/chi-square analysis |
| GET | `/api/signals` | List signals |
| PATCH | `/api/signals/{id}` | Update signal status |
| GET | `/api/batches` | List batches |
| GET | `/api/batches/{id}` | Batch detail with lineage |
| POST | `/api/batches` | Create batch |
| PATCH | `/api/batches/{id}/status` | Update batch status |
| POST | `/api/batches/{id}/movements` | Add movement |
| POST | `/api/batches/{id}/inspections` | Add inspection |
| POST | `/api/batches/{id}/recalls` | Add recall |
| PATCH | `/api/batches/recalls/{recallId}/status` | Update recall status |
| GET | `/api/interactions/check` | Check a drug pair |
| GET | `/api/interactions` | List interaction records |
| POST | `/api/interactions` | Create interaction record |
| GET | `/api/reports` | List reports |
| GET | `/api/reports/case/{caseId}` | Reports for a case |
| POST | `/api/reports/case/{caseId}` | Create report |
| PATCH | `/api/reports/{id}/status` | Advance report status |
| GET | `/api/analytics/dashboard` | Dashboard KPIs |
| GET | `/api/analytics/trends` | Trend series |
| GET | `/api/audit` | Audit entries |

Full request/response details and enum values: [API_DOCUMENTATION.md](./docs/API_DOCUMENTATION.md).

## 10. Enumerations

Use these values verbatim in API payloads and filters.

| Enum | Values |
|---|---|
| Seriousness | `NON_SERIOUS`, `SERIOUS`, `UNKNOWN` |
| Severity | `MILD`, `MODERATE`, `SEVERE`, `LIFE_THREATENING`, `UNKNOWN` |
| Outcome | `RECOVERED`, `RECOVERING`, `NOT_RECOVERED`, `FATAL`, `UNKNOWN` |
| Causality | `CERTAIN`, `PROBABLE`, `POSSIBLE`, `UNLIKELY`, `CONDITIONAL`, `UNASSESSABLE` |
| DrugStatus | `ACTIVE`, `SUSPENDED`, `DISCONTINUED`, `RECALLED`, `INVESTIGATIONAL` |
| Classification | `PRESCRIPTION`, `OVER_THE_COUNTER`, `CONTROLLED`, `BIOLOGIC`, `GENERIC`, `INVESTIGATIONAL` |
| BatchStatus | `MANUFACTURED`, `IN_STORAGE`, `DISTRIBUTED`, `QUARANTINED`, `RECALLED`, `EXPIRED` |
| MovementType | `MANUFACTURED`, `STORAGE`, `TRANSFER`, `DISTRIBUTION`, `RETURN`, `DISPOSAL` |
| InspectionResult | `PASS`, `FAIL`, `CONDITIONAL` |
| RecallClassification | `CLASS_I`, `CLASS_II`, `CLASS_III` |
| RecallStatus | `INITIATED`, `ONGOING`, `COMPLETED`, `CANCELLED` |
| SignalStatus | `NEW`, `UNDER_REVIEW`, `CONFIRMED`, `REFUTED`, `CLOSED` |
| ReportStatus | `DRAFT`, `UNDER_REVIEW`, `APPROVED`, `SUBMITTED`, `ACKNOWLEDGED` |
| ReportType | `ICSR`, `PSUR`, `DSUR`, `NAP`, `OTHER` |
| AgeGroup | `NEONATE`, `PEDIATRIC`, `ADULT`, `ELDERLY`, `UNKNOWN` |
| Sex | `MALE`, `FEMALE`, `OTHER`, `UNKNOWN` |

## 11. Case and Report Workflows

**Case:** `DRAFT` → submit (requires at least one adverse event, otherwise `422`) → `UNDER_REVIEW` via start-review → review decision `APPROVED` → close → `CLOSED`.

**Report:** `DRAFT` → `UNDER_REVIEW` → `APPROVED` → `SUBMITTED` → `ACKNOWLEDGED`; transitions are controlled and the report `version` increments.

## 12. AI Engine

The AI engine is advisory only. It exposes:

- `GET /health` — health and version,
- classification, summarization, prioritization, duplicate screening,
- signal/trend helpers used by the backend.

Training uses a **synthetic** adverse-event dataset and TF-IDF + linear classifier. Artifacts include a model version (for example `adverse-event-clf-1.0.0`), metrics, and a model card. The API attaches a disclaimer and model metadata to results.

Limitations: synthetic training data, no clinical validation, English-centric patterns, no causal inference, not suitable for autonomous decision-making. See [AI_ML_ARCHITECTURE.md](./docs/AI_ML_ARCHITECTURE.md).

## 13. Local Development

### 13.1 Backend

```powershell
cd backend
$env:MAVEN_OPTS="-Xmx512m"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

Default local API: `http://127.0.0.1:8080`. H2 is used for the `local` profile.

### 13.2 AI engine

```powershell
cd ai-engine
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
python -m uvicorn app.main:app --host 127.0.0.1 --port 8000
```

### 13.3 Frontend

```powershell
cd frontend
npm install
npm run dev
```

Configure the API base URL via `VITE_API_BASE_URL` (see `.env.example`).

### 13.4 Demo accounts

Password for all demo users: `PharmaGuard#2026`.

| User | Role |
|---|---|
| `admin` | ADMIN |
| `pv.specialist` | PV_SPECIALIST |
| `quality.officer` | QUALITY_OFFICER |
| `researcher` | RESEARCHER |
| `auditor` | AUDITOR |

## 14. Configuration

| Variable | Purpose |
|---|---|
| `API_PORT`, `WEB_PORT` | Published Compose ports (defaults 18093/18094) |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Database credentials |
| `JWT_SECRET` | Token signing secret (set a strong value) |
| `AI_SERVICE_URL` | Backend to AI engine base URL |
| `VITE_API_BASE_URL` | Frontend API base URL |
| `CORS_ALLOWED_ORIGINS` | Allowed browser origins |
| `RATE_LIMIT_*` | Request-rate limits |

Never commit `.env`. Use `.env.example` as the template.

## 15. Deployment

### Docker Compose

```bash
cp .env.example .env
docker compose -f infra/docker-compose.yml up --build
```

Services: `db` (PostgreSQL), `redis`, `ai` (FastAPI), `api` (Spring Boot), `web` (Nginx-served frontend). Health checks gate startup. Published ports default to `18093` (API) and `18094` (web).

The Nginx config proxies `/api`, `/actuator`, `/v3/api-docs`, and `/swagger-ui`, applies SPA fallback, and sets baseline security headers.

See [DEPLOYMENT.md](./docs/DEPLOYMENT.md).

## 16. Testing

| Suite | Location | Notes |
|---|---|---|
| Backend integration | `backend/src/test/java/.../integration/ApiIntegrationTest.java` | Auth, cases, workflow, AI-assisted endpoints |
| Backend smoke | `backend/src/test/java/.../PharmaGuardApplicationTests.java` | Context load |
| AI engine | `ai-engine/tests/` | pytest engine/model checks |
| Frontend | `tests/frontend/` | Build/type validation guidance |
| Security/integration | `tests/security/`, `tests/integration/` | Checklist-driven validation map |

Run:

```powershell
cd backend; .\mvnw.cmd test
cd ../ai-engine; python -m pytest -q
cd ../frontend; & "D:\nodejs\npm.cmd" run build
```

Results are recorded in [TESTING.md](./docs/TESTING.md). Tests use synthetic data and local profiles.

## 17. Security and Privacy

- JWT authentication and method-level RBAC.
- Sensitive patient/reporter fields encrypted at rest in the model layer and exposed via restricted endpoints.
- Request validation, centralized error handling, rate limiting.
- Audit logging for sensitive operations.
- Secrets via environment variables; `.env` ignored by Git.
- No real data, no external PHI processing by default.

Hardening and limitations: [SECURITY_AND_PRIVACY.md](./docs/SECURITY_AND_PRIVACY.md). Report vulnerabilities per [SECURITY.md](./SECURITY.md).

## 18. Observability and Operations

- `GET /actuator/health` for liveness/readiness.
- AI `GET /health` for engine status/version.
- Audit endpoint for governance review.
- Compose health checks and restart-friendly service separation.

## 19. Performance Notes

- Pagination/filtering on list endpoints.
- Lightweight options endpoint for selectors.
- Custom SVG charts avoid heavy chart dependencies.
- AI calls use explicit connect/read timeouts.
- Keep the AI engine co-located with the API in private networks.

## 20. Limitations and Responsible Use

- Synthetic data only; no real-world validation.
- AI output is advisory and may be wrong.
- Not a medical device and not regulatory-approved.
- No prescriptions, allergies, dosage engine, or patient management.
- No live external medicine database integration.
- Do not deploy for real patient data without privacy/security/regulatory review.

## 21. Roadmap

1. External reference-data integrations with provenance and licensing review.
2. Stronger signal statistics and configurable thresholds.
3. Expanded automated tests (frontend E2E, AI quality gates, security scans).
4. Observability (metrics, tracing) and deployment hardening.
5. Formal validation documentation before any real-world use.

## 22. Documentation Index

| Document | Purpose |
|---|---|
| [PROJECT_OVERVIEW.md](./docs/PROJECT_OVERVIEW.md) | Scope and features |
| [SYSTEM_ARCHITECTURE.md](./docs/SYSTEM_ARCHITECTURE.md) | Components and flows |
| [TECHNICAL_ARCHITECTURE.md](./docs/TECHNICAL_ARCHITECTURE.md) | Implementation details |
| [DATABASE_DESIGN.md](./docs/DATABASE_DESIGN.md) | Entities and relationships |
| [API_DOCUMENTATION.md](./docs/API_DOCUMENTATION.md) | Endpoints and payloads |
| [AI_ML_ARCHITECTURE.md](./docs/AI_ML_ARCHITECTURE.md) | Model and limitations |
| [MEDICINE_INTELLIGENCE.md](./docs/MEDICINE_INTELLIGENCE.md) | Catalog intelligence |
| [DRUG_SAFETY_ANALYSIS.md](./docs/DRUG_SAFETY_ANALYSIS.md) | Safety analysis |
| [DRUG_INTERACTION_WORKFLOW.md](./docs/DRUG_INTERACTION_WORKFLOW.md) | Interaction checks |
| [PHARMACEUTICAL_DATA.md](./docs/PHARMACEUTICAL_DATA.md) | Data sources and governance |
| [PRESCRIPTION_MANAGEMENT.md](./docs/PRESCRIPTION_MANAGEMENT.md) | Boundaries (not implemented) |
| [PATIENT_SAFETY.md](./docs/PATIENT_SAFETY.md) | Privacy and safeguards |
| [SECURITY_AND_PRIVACY.md](./docs/SECURITY_AND_PRIVACY.md) | Controls |
| [DEPLOYMENT.md](./docs/DEPLOYMENT.md) | Run and deploy |
| [TESTING.md](./docs/TESTING.md) | Executed tests |
| [TROUBLESHOOTING.md](./docs/TROUBLESHOOTING.md) | Common issues |

## 23. Contributing

See [CONTRIBUTING.md](./CONTRIBUTING.md). Keep changes safe, documented, tested, and free of secrets or real patient data.

## 24. License

MIT © 2026 N J Bala Manikantan. See [LICENSE](./LICENSE).

## 25. Author

**N J Bala Manikantan** — [GitHub: Njbalamani](https://github.com/Njbalamani)
