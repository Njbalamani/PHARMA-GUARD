# Security and Privacy

## 1. Security model

| Control | Implementation |
|---|---|
| Authentication | JWT bearer tokens |
| Authorization | Role-based access control (method/route level) |
| Sensitive data | Encrypted at rest; restricted read endpoints |
| Input validation | Bean Validation and structured errors |
| Audit | Audit log for sensitive actions |
| Rate limiting | Configurable request limits |
| Secrets | Environment variables; `.env` excluded from Git |
| Transport | TLS expected at edge in production |
| Headers | Nginx baseline security headers |

## 2. Roles

`ADMIN`, `PV_SPECIALIST`, `QUALITY_OFFICER`, `RESEARCHER`, `AUDITOR`.

Least-privilege expectations: admin for user/config changes; quality roles for batch/recall operations; PV roles for cases/reports; research/audit read-oriented.

## 3. Sensitive data handling

- Patient/reporter identifiers are encrypted at rest in the model layer.
- Access is limited to elevated roles through dedicated endpoints.
- Demo data is synthetic.
- No real patient data should be added without formal governance.

## 4. Application hardening checklist

- [ ] Set a strong `JWT_SECRET`; rotate periodically.
- [ ] Use unique database credentials; never defaults in production.
- [ ] Restrict actuator and Swagger exposure in production.
- [ ] Terminate TLS at the edge and enforce HTTPS.
- [ ] Restrict CORS to trusted origins.
- [ ] Run services as non-root users.
- [ ] Scan images/dependencies and patch regularly.
- [ ] Centralize logs and monitor for anomalies.
- [ ] Back up the database and test restores.
- [ ] Review rate limits for expected traffic.

## 5. Privacy

- Data minimization and purpose limitation.
- Retention/deletion policy by deployment.
- Access reviews and audit monitoring.
- No external data sharing by default.
- AI engine does not require real patient identifiers.

## 6. Known limitations

- This is a reference platform, not certified for regulated production use.
- Local H2 profile is for development.
- Compose defaults are development-oriented.
- No SIEM, WAF, or secrets manager is bundled.

## 7. Vulnerability reporting

See [../SECURITY.md](../SECURITY.md). Do not open public issues for sensitive vulnerabilities.
