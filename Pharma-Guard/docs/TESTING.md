# Testing and Validation

## 1. Summary of executed checks

Validated from the organized `Pharma-Guard/` folder.

| Check | Command | Result |
|---|---|---|
| Backend tests | `cd backend; .\mvnw.cmd test` | **12 passed, 0 failed, 0 errors, 0 skipped** (11 `ApiIntegrationTest`, 1 `PharmaGuardApplicationTests`) |
| AI engine tests | `cd ai-engine; python -m pytest -q` | **9 passed** |
| Frontend typecheck + build | `cd frontend; npm run build` | **Passed** — 46 modules, JS 288.49 kB (gzip 83.16 kB), CSS 34.52 kB (gzip 7.39 kB) |
| Compose configuration | `docker compose -f infra/docker-compose.yml config --quiet` | Configuration validated (image builds not run in the constrained dev environment) |

Backend tests use the `test` profile with H2 and synthetic seed data. No real patient data is used.

## 2. Backend coverage

`ApiIntegrationTest` exercises authentication and representative API workflows including catalog, safety cases, adverse events, review workflow, signals, batches, interactions, reports, analytics, and AI-assisted calls (with a stubbed/offline path where applicable). `PharmaGuardApplicationTests` verifies the application context loads.

## 3. AI engine coverage

Pytest validates the advisory engine endpoints and model-artifact behavior on synthetic data, including health and prediction contract behavior.

## 4. Frontend validation

The frontend is validated by strict TypeScript compilation and a production Vite build. There is no separate unit/E2E runner configured; add one before claiming broader coverage.

## 5. Manual smoke test

`scripts/smoke-test.ps1` can exercise a running local stack: login, dashboard KPIs, and AI classification. local backend was previously smoke-tested successfully (dashboard returned 6 cases, 2 signals, 5 batches; average processing 30.0 days; AI classify returned a category with model metadata).

## 6. Test map

| Category | Location |
|---|---|
| Backend | `tests/backend/README.md` + `backend/src/test/java/` |
| Integration | `tests/integration/README.md` |
| AI | `tests/ai/README.md` + `ai-engine/tests/` |
| Drug safety | `tests/drug-safety/README.md` |
| Security | `tests/security/README.md` |
| Frontend | `tests/frontend/README.md` |

## 7. Reproduce

```powershell
cd Pharma-Guard/backend
$env:MAVEN_OPTS="-Xmx512m"
.\mvnw.cmd test

cd ../ai-engine
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
python -m pytest -q

cd ../frontend
npm install
npm run build
```

## 8. Not covered

- Real-world/clinical validation.
- Live external database integrations.
- Full browser E2E journeys.
- Automated security scanning/penetration testing.
- Load/performance testing at production scale.
