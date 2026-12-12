# Patient Safety

## 1. Principles

1. **Human oversight** — AI is advisory; qualified reviewers make decisions.
2. **Minimum necessary data** — collect only what the workflow needs.
3. **Least privilege** — sensitive fields are role-restricted.
4. **Traceability** — critical actions are audited.
5. **Transparency** — model version and disclaimers accompany AI output.

## 2. Safeguards in the platform

| Safeguard | Implementation |
|---|---|
| Sensitive field protection | Encrypted at rest; restricted endpoints |
| Role-based access | JWT + role checks |
| Workflow control | Explicit case/report state transitions |
| Audit trail | Sensitive operations recorded |
| Advisory AI | Disclaimers and model metadata |
| Synthetic demo data | No real patient records bundled |

## 3. What the platform does not do

- It does not diagnose or treat patients.
- It does not determine causality definitively.
- It does not provide dosage or prescribing guidance.
- It does not replace professional medical judgment.
- It is not a validated medical device.

## 4. Deployment responsibilities

Operators deploying for real use must:

- complete privacy and security assessments,
- define access and retention policies,
- validate integrations and data sources,
- train users,
- and establish incident and governance processes.

## 5. Reporting concerns

For security issues, follow [../SECURITY.md](../SECURITY.md). For clinical or product concerns, engage qualified pharmacovigilance leadership.
