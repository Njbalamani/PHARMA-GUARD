# Drug Safety Analysis

## 1. Purpose

This document describes the safety-analysis workflow implemented in PharmaGuard AI: safety cases, adverse events, assessments, AI advice, signal screening, and quality traceability.

## 2. Safety case workflow

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> UNDER_REVIEW: submit + start-review
    UNDER_REVIEW --> APPROVED: review APPROVED
    APPROVED --> CLOSED: close
    UNDER_REVIEW --> DRAFT: review rejected/changes
    CLOSED --> [*]
```

Rules:

- A case starts as `DRAFT`.
- Submission requires at least one adverse event; otherwise the API returns `422`.
- Review records a decision and comment.
- Closure is explicit and audited.

## 3. Adverse events and assessments

- Adverse events capture term, severity, seriousness, outcome, onset, and description.
- Assessments capture structured evaluation such as causality, severity, and reviewer notes.
- Enumerations are fixed (see API documentation) to prevent inconsistent data.

## 4. AI-assisted analysis

| Feature | Role |
|---|---|
| Classification | Suggests event category for triage |
| Summarization | Condenses narrative for reviewers |
| Prioritization | Suggests review priority |
| Duplicate screening | Flags potentially related cases |

AI output is advisory, includes a disclaimer and model metadata, and never changes workflow state automatically.

## 5. Signal detection

- Screening uses PRR and chi-square statistics.
- Signals are stored with status: `NEW`, `UNDER_REVIEW`, `CONFIRMED`, `REFUTED`, `CLOSED`.
- Human review determines whether a signal warrants action.
- Statistical output is not proof of causality.

## 6. Batch and recall analysis

- Batch lineage shows manufacturing through movement, inspection, and recall.
- Inspection results (`PASS`, `FAIL`, `CONDITIONAL`) and recall classes (`CLASS_I/II/III`) are structured.
- Recall status transitions are controlled.

## 7. Patient safety safeguards

- Sensitive patient/reporter data is role-restricted and encrypted at rest.
- No real patient data is included.
- AI does not provide medical advice.
- Human oversight is mandatory for safety decisions.

## 8. Known limitations

- Synthetic data; no validated real-world signal performance.
- No causal inference or clinical adjudication.
- No external regulatory database integration.
