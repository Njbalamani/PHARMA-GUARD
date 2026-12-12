# AI Dataset Card — Adverse-Event Category Classifier

## Overview
- **Dataset name:** `adverse_event_synthetic`
- **Generator:** `app/models/dataset.py`
- **Rows:** 900 (90 per class, 10 classes)
- **Format:** CSV with `text` and `label`
- **Generation seed:** 42 (deterministic)
- **SHA-256:** written to `artifacts/metrics.json` at training time

## Classes
dermatologic, gastrointestinal, hepatic, cardiac, neurologic, hematologic,
respiratory, renal, psychiatric, endocrine.

## Construction
Synthetic narratives are assembled from curated template sentences with class-
specific clinical terminology, randomized prefixes/suffixes and occasional
template concatenation. The dataset exists solely to validate the engineering
pipeline (training, versioning, evaluation, serving).

## Intended use
- Engineering validation of text-classification, confidence reporting and
  evaluation plumbing.
- Demonstration of decision-support routing for human pharmacovigilance review.

## Out of scope / limitations
- **Not clinical evidence.** No real patient data is included.
- Synthetic text does not represent the distribution of real safety reports.
- Ten broad categories; **not** MedDRA coding.
- Reported accuracy/F1 do not transfer to production clinical data.
- No external LLM, no medical knowledge graph, no regulatory claims.

## Ethical and safety notes
All API responses include a decision-support disclaimer. AI output must never be
treated as a confirmed medical conclusion, causality finding or regulatory
decision. The platform does not generate interaction data or treatment advice.
