# Pharmaceutical Data

## 1. Data categories in the platform

| Category | Examples | Storage |
|---|---|---|
| Product master | Drug, strength, form, classification, status | Relational |
| Product history | Version snapshots | Relational |
| Controlled documents | Product documents | Document storage |
| Reference data | Manufacturers, ingredients | Relational |
| Safety data | Cases, events, assessments | Relational (restricted fields) |
| Quality data | Batches, movements, inspections, recalls | Relational |
| Signals | PRR/chi-square results and status | Relational |
| Reports | Regulatory report workflow | Relational |
| Governance | Audit log | Relational |

## 2. Synthetic data policy

All bundled records are synthetic and created by a demo initializer. The repository contains **no real patient data** and must not be used to store real patient data without completing security, privacy, and regulatory review.

## 3. Data quality principles

- Use fixed enumerations for controlled fields.
- Capture dates, actors, and status transitions where relevant.
- Preserve product version history.
- Keep document metadata with controlled files.
- Validate inputs at the API boundary.

## 4. External data integrations

Not implemented. There are no live connections to medicine databases, regulatory systems, or hospital records. Any future integration must address:

- licensing and permitted use,
- provenance and source versioning,
- data mapping and normalization,
- privacy and access controls,
- audit requirements.

See [`integrations/README.md`](../integrations/README.md).

## 5. Data retention and privacy

Real deployments should define retention, deletion, and access policies aligned with applicable regulations. Sensitive patient/reporter fields are encrypted at rest and exposed through restricted endpoints.
