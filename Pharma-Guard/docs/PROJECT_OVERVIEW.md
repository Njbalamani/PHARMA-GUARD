# Project Overview

## 1. What PharmaGuard AI is

PharmaGuard AI is a full-stack pharmaceutical safety and medicine-intelligence platform. It combines a React console, a Spring Boot API, and an advisory FastAPI AI engine to support pharmacovigilance and quality workflows with role-based access control and auditability.

It is a **reference implementation**, not a certified medical product or regulatory system.

## 2. Problem

Pharmaceutical safety operations are often fragmented across spreadsheets, email, and disconnected quality systems. This makes it hard to:

- capture structured adverse-event data consistently,
- review and approve safety cases quickly,
- detect signals early,
- trace batches during recalls,
- screen drug interactions,
- and demonstrate audit readiness.

## 3. Solution

One workspace for:

| Workflow | Implementation |
|---|---|
| Product master | Drug catalog, manufacturer/ingredient references, versions, documents |
| Safety cases | Case intake, adverse events, assessments, review, follow-up |
| AI support | Classification, summarization, prioritization, duplicate screening |
| Signals | PRR/chi-square screening and status review |
| Quality | Batch movements, inspections, recalls, lineage |
| Interactions | Drug-pair screening and curated records |
| Reporting | ICSR/PSUR/DSUR/NAP workflow with controlled transitions |
| Governance | JWT RBAC, audit log, rate limits |

## 4. Users

| Persona | Primary needs |
|---|---|
| Pharmacovigilance specialist | Intake, assessment, AI assistance, reports |
| Quality officer | Batch status, inspections, recalls |
| Researcher | Read-oriented safety and trend analysis |
| Auditor | Audit trail and oversight |
| Administrator | Users, configuration, full operations |

## 5. Scope boundaries

**Implemented:** See the feature inventory in the technical README.

**Not implemented and intentionally not claimed:**

- clinical diagnosis or medical advice,
- causality determination,
- dosage recommendations or prescribing,
- patient/allergy management,
- external live medicine databases,
- automated regulatory submission,
- validated real-world ML performance.

## 6. Guiding principles

1. **Human oversight** — AI is advisory; review states are explicit.
2. **Traceability** — sensitive operations are audited.
3. **Least privilege** — RBAC and sensitive-field controls.
4. **Honest scope** — documentation distinguishes implemented vs planned.
5. **Safe demos** — synthetic data only.

## 7. Success criteria for this reference project

- The application builds and runs locally and with Compose configuration.
- Core workflows are exercised by automated tests.
- API and architecture are documented.
- No secrets or real patient data are stored in the repository.
- Limitations are clearly disclosed.
