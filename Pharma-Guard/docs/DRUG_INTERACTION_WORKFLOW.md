# Drug Interaction Workflow

## 1. Overview

PharmaGuard AI provides drug-interaction **screening and record management**. It helps teams surface potential interactions and keep curated interaction records with severity and evidence notes.

It is a decision-support aid, not a clinical pharmacology reference.

## 2. Workflow

```mermaid
flowchart TD
    A[Select drug pair] --> B[GET /api/interactions/check]
    B --> C{Curated record found?}
    C -->|Yes| D[Return severity, mechanism, evidence, warning]
    C -->|No| E[Return no-known-record advisory]
    D --> F[Human reviewer evaluates]
    E --> F
    F --> G[Optionally create/update curated record]
    G --> H[Record available for future checks]
```

## 3. Data captured

| Field | Purpose |
|---|---|
| Drug pair | Identifies the interacting medicines |
| Severity | Relative concern level |
| Mechanism | Pharmacological explanation (where known) |
| Evidence | Source notes / rationale |
| Warning | Reviewer-facing caution text |

## 4. API

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/interactions/check` | Screen a drug pair |
| GET | `/api/interactions` | List curated records |
| POST | `/api/interactions` | Create a curated record |

## 5. Safety rules

- Results are advisory and may be incomplete.
- Absence of a record does **not** mean absence of interaction.
- Always consult authoritative clinical references and qualified professionals.
- Do not use for prescribing, dosing, or autonomous clinical decisions.

## 6. Limitations

- No live external interaction database.
- Records are synthetic/demo unless curated by the operator.
- No dosage or patient-specific risk calculation.
