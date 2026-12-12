# Deployment

## 1. Docker Compose (recommended demo)

```bash
cd Pharma-Guard
cp .env.example .env
docker compose -f infra/docker-compose.yml up --build
```

| Service | Role | Default port |
|---|---|---|
| `web` | Nginx + built frontend | 18094 |
| `api` | Spring Boot API | 18093 |
| `ai` | FastAPI AI engine | internal |
| `db` | PostgreSQL 16 | internal |
| `redis` | Cache/rate-limit infrastructure | internal |

Healthchecks gate startup; data volumes persist PostgreSQL data. Nginx proxies API, actuator, OpenAPI, and Swagger routes and applies SPA fallback.

## 2. Configuration

Copy `.env.example` to `.env` and set strong values:

| Variable | Notes |
|---|---|
| `API_PORT`, `WEB_PORT` | Published ports |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Database credentials |
| `JWT_SECRET` | Strong random secret |
| `AI_SERVICE_URL` | Backend → AI engine URL |
| `CORS_ALLOWED_ORIGINS` | Trusted origins |
| `VITE_API_BASE_URL` | Frontend API base |
| `RATE_LIMIT_*` | Request limits |

Never commit `.env`.

## 3. Local development

### Backend (H2)

```powershell
cd backend
$env:MAVEN_OPTS="-Xmx512m"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

### AI engine

```powershell
cd ai-engine
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
python -m uvicorn app.main:app --host 127.0.0.1 --port 8000
```

### Frontend

```powershell
cd frontend
npm install
npm run dev
```

## 4. Build artifacts

```powershell
cd backend; .\mvnw.cmd -DskipTests package
cd ../frontend; npm run build
```

- Backend: runnable Spring Boot jar in `backend/target`.
- Frontend: static bundle in `frontend/dist`.

## 5. Production hardening

- Use managed PostgreSQL and secrets management.
- Terminate TLS at a reverse proxy/load balancer.
- Restrict actuator/Swagger.
- Add observability (metrics, logs, tracing).
- Pin and scan images; run as non-root.
- Use managed migrations rather than ad-hoc schema changes.

## 6. Health checks

| Service | Check |
|---|---|
| API | `GET /actuator/health` |
| AI | `GET /health` |
| Web | HTTP 200 on `/` |
