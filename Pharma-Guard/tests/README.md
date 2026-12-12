# Test Suite Map

| Suite | Real location | Command |
|---|---|---|
| Backend API integration | `backend/src/test/java/com/pharmaguard/api/integration/ApiIntegrationTest.java` | `cd backend; .\mvnw.cmd test` |
| Backend context smoke | `backend/src/test/java/com/pharmaguard/api/PharmaGuardApplicationTests.java` | same |
| AI engine | `ai-engine/tests/` | `cd ai-engine; python -m pytest -q` |
| Frontend build/typecheck | `frontend/` | `cd frontend; npm run build` |

The subfolders categorize coverage areas and point to the authoritative tests. They are not duplicate test copies.
