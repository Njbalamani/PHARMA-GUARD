# System Architecture

## 1. Overview

PharmaGuard AI uses a three-tier architecture with a separate advisory AI service:

```mermaid
flowchart TB
    subgraph Client
      WEB[React + TypeScript Console]
    end
    subgraph Platform
      NGINX[Nginx / Vite Dev Proxy]
      API[Spring Boot API]
      AUD[Audit Logging]
    end
    subgraph Data
      DB[(PostgreSQL 16 / H2 local)]
      DOC[(Document Storage)]
    end
    subgraph Intelligence
      AI[FastAPI AI Engine]
      MOD[(joblib Model + Model Card)]
    end
    WEB --> NGINX --> API
    API --> DB
    API --> DOC
    API --> AUD
    API -->|HTTP JSON| AI --> MOD
```

## 2. Components

### 2.1 React console

- Role-aware navigation and route guards.
- API client attaches the JWT bearer token.
- Forms and tables cover catalog, cases, signals, batches, interactions, reports, audit, and profile.
- Custom SVG charts and icons keep the bundle small.
- AI results are shown with disclaimers and require human review.

### 2.2 Spring Boot API

- JWT authentication with Spring Security.
- Method/route-level role authorization.
- Bean Validation on request payloads.
- JPA persistence with PostgreSQL in Docker and H2 for local/test.
- Service layer enforces workflow rules (case/report transitions, duplicate guards, etc.).
- Audit logging for sensitive actions.
- Backend AI client with explicit timeouts and JSON serialization.

### 2.3 AI engine

- FastAPI service exposing health and advisory prediction endpoints.
- scikit-learn + TF-IDF classifier trained on a synthetic dataset.
- Model artifacts and model card stored with the service.
- Every response carries disclaimer/model metadata through the backend integration.

### 2.4 Data stores

- PostgreSQL for persistent Compose deployments.
- H2 for local development and tests.
- Document storage for controlled drug documents.
- Redis included in Compose as infrastructure for caching/rate limiting.

### 2.5 Edge / proxy

- Nginx serves the built frontend.
- Proxies `/api`, `/actuator`, `/v3/api-docs`, and `/swagger-ui` to the API.
- Provides SPA fallback and baseline security headers.

## 3. Communication

| From | To | Protocol |
|---|---|---|
| Browser | Nginx/Vite | HTTPS/HTTP |
| Browser | API | JSON over `/api` with JWT |
| API | PostgreSQL | JDBC |
| API | AI engine | HTTP JSON |
| API | Document storage | Filesystem abstraction |
| Operator | Actuator health | HTTP |

## 4. Security zones

```mermaid
flowchart LR
    I[Internet/User] -->|TLS terminated at edge| E[Web/Proxy]
    E -->|authenticated API calls| A[Application zone]
    A -->|private network| D[(Database)]
    A -->|private network| AI[AI engine]
```

In production, place the API, database, and AI engine on private networks, terminate TLS at the edge, and restrict access to actuator/Swagger.

## 5. Deployment topology (Compose)

Services: `db`, `redis`, `ai`, `api`, `web`. Health checks gate dependencies. Default published ports: API `18093`, web `18094`.

## 6. Failure behavior

- If the AI engine is unavailable, AI-assisted calls fail safely with an error; core safety workflows continue.
- If the database is unavailable, the API cannot serve requests; health checks fail.
- The frontend surfaces API errors with user-facing messages.
