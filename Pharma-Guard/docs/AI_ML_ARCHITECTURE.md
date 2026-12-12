# AI / ML Architecture

## 1. Purpose

The AI engine provides **advisory decision support** to accelerate pharmacovigilance triage. It never makes final medical, causality, or regulatory decisions.

## 2. Capabilities

| Capability | Description | Consumer |
|---|---|---|
| Adverse-event classification | Suggests a category for event text | Case classify endpoint |
| Case summarization | Produces a short case summary | Case summarize endpoint |
| Prioritization | Suggests triage priority | Case prioritize endpoint |
| Duplicate screening | Flags potentially similar cases | Case duplicates endpoint |
| Signal/trend helpers | Supports analysis views | Backend analytics/signals |

## 3. Pipeline

```mermaid
flowchart LR
    A[Synthetic dataset] --> B[Preprocessing]
    B --> C[TF-IDF features]
    C --> D[Linear classifier training]
    D --> E[Evaluation metrics]
    E --> F[Model artifact + model card]
    F --> G[FastAPI serving]
    G --> H[Backend AI client]
    H --> I[Human review]
```

## 4. Model

- Backend: scikit-learn linear classifier over TF-IDF features.
- Training data: synthetic adverse-event examples.
- Artifacts: joblib model, metrics, model card.
- Reported model version example: `adverse-event-clf-1.0.0`.

## 5. Serving contract

The AI engine exposes a health endpoint and prediction endpoints. The backend sends JSON requests with explicit timeouts and returns advisory results to the UI with model version and disclaimer metadata.

## 6. Safety controls

- Advisory-only presentation with disclaimers.
- Human review is required before action.
- No autonomous case approval or report submission.
- Synthetic data; no real patient information.

## 7. Evaluation and limitations

| Limitation | Impact |
|---|---|
| Synthetic training data | Not representative of real-world distribution |
| No clinical validation | Cannot be used as evidence of safety or efficacy |
| Text-only signals | Misses structured clinical context |
| English-centric | Reduced performance on other languages |
| No causal inference | Cannot determine causality |

## 8. Responsible AI

- Do not use outputs to diagnose, prescribe, or determine causality.
- Monitor model behavior and drift before any expanded use.
- Maintain a model card and version history.
- Require domain expert review of any proposed clinical use.
- Validate against representative data under governance before production use.

## 9. Future work

- Curated, licensed reference datasets with provenance.
- Calibration and fairness evaluation.
- Human-in-the-loop feedback capture.
- Drift monitoring and model registry integration.
