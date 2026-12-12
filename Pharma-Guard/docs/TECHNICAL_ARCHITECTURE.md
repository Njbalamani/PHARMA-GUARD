# Technical Architecture

## 1. Backend (Spring Boot)

| Concern | Implementation |
|---|---|
| Language/runtime | Java 21 |
| Framework | Spring Boot 3.3 |
| Security | Spring Security, JWT filter, method security |
| Persistence | Spring Data JPA, Hibernate |
| Validation | Jakarta Bean Validation |
| Docs | Springdoc OpenAPI / Swagger UI |
| Build | Maven Wrapper (`mvnw`) |

### 1.1 Packages

```text
com.pharmaguard.api
├── client        # AI engine HTTP client
├── common        # shared errors, enums, helpers
├── config        # security, REST client, rate limits, OpenAPI
├── domain        # JPA entities
├── dto           # request/response records
├── repo          # Spring Data repositories
├── security      # JWT service/filter, user principal
├── seed          # synthetic demo data initializer
├── service       # business workflows
└── web           # REST controllers
```

### 1.2 Controllers

`AuthController`, `DrugController`, `CatalogController`, `CaseController`, `SignalController`, `BatchController`, `InteractionController`, `ReportController`, `AnalyticsController`, `AuditController`.

### 1.3 Workflow enforcement

- Case submission requires at least one adverse event.
- Case review and report transitions are validated against allowed states.
- Report version increments on status change.
- Duplicate/relationship checks prevent invalid records.

### 1.4 Error handling

Centralized exception handling maps validation, authorization, not-found, conflict, and unprocessable cases to structured API errors.

## 2. Frontend (React + TypeScript)

| Concern | Implementation |
|---|---|
| Build | Vite 6 |
| Language | TypeScript 5 |
| Routing | React Router 6 with protected routes |
| State | Context providers (auth, toast) + page-local state |
| Styling | Hand-authored CSS design system (dark navy/teal/gold) |
| API | Typed fetch client with JWT header and error handling |

Pages: Login, Dashboard, Drugs, Cases, Signals, Batches, Interactions, Reports, Audit, Profile.

Design notes:

- Custom inline SVG icon set and charts avoid extra dependencies.
- Responsive layout for desktop-first safety operations.
- Clear risk/warning color semantics and AI disclaimers.

## 3. AI Engine (FastAPI)

| Concern | Implementation |
|---|---|
| Runtime | Python 3 |
| Framework | FastAPI + Uvicorn |
| ML | scikit-learn, pandas, joblib |
| Tests | pytest |

Exposes health plus advisory endpoints consumed by the backend AI client. Training is reproducible from a synthetic dataset, and artifacts include a model card and metrics.

## 4. Data and configuration

- PostgreSQL in Compose; H2 for local/test.
- Environment-driven configuration for ports, database, JWT, CORS, AI URL, and rate limits.
- Document storage abstracted for controlled files.

## 5. Integration contracts

Backend → AI engine uses JSON over HTTP. On failure, AI-assisted endpoints return an error and core workflows remain available. The backend sends fully serialized JSON bodies and uses explicit connect/read timeouts.

## 6. Build and runtime

```text
frontend: npm run build -> static assets served by Nginx
backend:  mvnw package    -> runnable Spring Boot jar
ai:       uvicorn app.main:app
```

## 7. Quality attributes

| Attribute | Approach |
|---|---|
| Security | JWT, RBAC, sensitive endpoints, audit, secrets via env |
| Traceability | Audit log and controlled workflow states |
| Maintainability | Layered backend, typed frontend, documented API |
| Portability | Docker Compose and local profiles |
| Safety | Advisory AI, explicit disclaimers, synthetic data |
