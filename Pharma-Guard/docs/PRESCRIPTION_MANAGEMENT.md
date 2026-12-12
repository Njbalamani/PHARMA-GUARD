# Prescription Management

## Status: Not implemented

PharmaGuard AI does **not** implement prescription creation, prescribing, dispensing, or dosage recommendation. These capabilities are intentionally out of scope.

## Why

Prescription and dosage functionality is clinically high-risk and requires:

- validated clinical decision support,
- licensed reference data,
- regulatory compliance,
- dosage calculation safeguards,
- and qualified clinical governance.

The platform focuses on pharmacovigilance and quality workflows where it can provide safe, auditable, advisory support.

## What exists instead

| Adjacent capability | Where |
|---|---|
| Product catalog and status | Drug module |
| Safety case and adverse events | Case module |
| Drug interaction screening | Interaction module |
| Batch traceability and recall | Batch module |

## Safe boundary

- Do not use this platform to generate prescriptions or dosage instructions.
- Do not treat interaction output as prescribing guidance.
- Consult authoritative clinical references and qualified professionals.

## Future considerations

Any future prescription capability would require a separate validated design, clinical review, and regulatory strategy before implementation.
