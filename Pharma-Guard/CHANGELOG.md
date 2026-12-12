# Changelog

All notable changes to PharmaGuard AI are documented here. The project follows a lightweight semantic-versioning approach for its reference releases.

## [1.0.0] - 2026

### Added

- React + TypeScript safety console (dashboard, drugs, cases, signals, batches, interactions, reports, audit, profile).
- Spring Boot API with JWT RBAC, audit logging, validation, and rate limiting.
- FastAPI advisory AI engine (classification, summarization, prioritization, duplicate screening).
- Drug catalog with versions and controlled documents.
- Safety case workflow with adverse events, assessments, review, and follow-ups.
- Signal detection using PRR and chi-square screening.
- Batch traceability with movements, inspections, and recalls.
- Drug interaction screening and curated records.
- Regulatory report workflow with controlled transitions.
- Analytics dashboard and trends.
- Docker Compose deployment with PostgreSQL, Redis, AI, API, and Nginx-served frontend.
- Documentation set, architecture diagrams, brand assets, and smoke test.
- Synthetic demo data initializer.

### Fixed

- AI client now sends a serialized JSON request body with explicit timeouts.
- Analytics average processing days uses the received date and handles closed-before-received records.
- H2 runtime dependency for local profile execution.
- Case/report workflow status updates.
- Frontend build issues (typing and package metadata).
- Drug modal stacking behavior.

### Known limitations

- Synthetic data only; no real-world validation.
- No prescriptions, allergies, dosage engine, patient management, or external live medicine databases.
- Reference implementation, not certified for regulated production use.

## Unreleased

- Planned: expanded automated tests, observability, external reference-data integrations with provenance, and further signal analytics.
