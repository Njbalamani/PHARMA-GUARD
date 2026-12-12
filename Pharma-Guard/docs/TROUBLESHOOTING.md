# Troubleshooting

## 1. `npm.ps1` cannot be loaded / execution policy

Use the command shim directly on Windows:

```powershell
& "C:\Program Files\nodejs\npm.cmd" install
& "C:\Program Files\nodejs\npm.cmd" run build
```

Or adjust the execution policy for the current user.

## 2. Frontend build: PostCSS/config not found

A UTF-8 BOM in `package.json` can break config loading. Save the file as UTF-8 **without BOM** and reinstall/build.

## 3. Backend fails with missing H2

Ensure the H2 dependency is available at runtime for the `local` profile (not test-only). Rebuild after dependency changes:

```powershell
.\mvnw.cmd -DskipTests package
```

## 4. Port already in use

Other services may occupy common ports. Set `API_PORT`, `WEB_PORT`, or run local profiles on alternate ports:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local" "-Dspring-boot.run.arguments=--server.port=18092"
```

## 5. AI-assisted endpoint returns an error

- Confirm the AI engine is running and reachable at `AI_SERVICE_URL`.
- Check the AI service `GET /health`.
- Review backend timeouts in the REST client configuration.
- AI failure should not block core case/catalog/quality workflows.

## 6. Login fails

- Use the seeded demo accounts and password `PharmaGuard#2026` (demo only).
- Confirm the backend is running and `POST /api/auth/login` works via Swagger.
- Check `JWT_SECRET` and token expiry.

## 7. Case submission returns `422`

A case must have at least one adverse event before submission. Add an event first.

## 8. Database connection issues in Compose

- Verify `.env` values and that `db` is healthy.
- Check published ports and service names.
- Remove stale volumes only if you intend to reset data.

## 9. Docker build not feasible on low-resource machines

Validate configuration only:

```bash
docker compose -f infra/docker-compose.yml config --quiet
```

Then build services individually when resources allow.

## 10. Reset demo data

Local profiles use in-memory H2 by default, so data resets on restart. For Compose, manage PostgreSQL volumes deliberately.

## 11. Maven memory issues

```powershell
$env:MAVEN_OPTS="-Xmx512m"
```

And keep surefire argLine modest if the machine is constrained.

## 12. Where to look

- API logs: backend console output.
- AI logs: Uvicorn console output.
- Frontend errors: browser devtools console/network tab.
- Audit issues: `GET /api/audit` and database records.
