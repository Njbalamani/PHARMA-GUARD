# Medicine Intelligence

## 1. Scope

The medicine-intelligence domain in PharmaGuard AI currently covers the **product master** and its safety metadata. It is implemented through the drug catalog, versioning, documents, and the safety workflows that reference drugs.

## 2. Implemented intelligence surfaces

| Surface | Implementation |
|---|---|
| Product identity | Name, generic name, strength, dosage form |
| Classification | Prescription, OTC, controlled, biologic, generic, investigational |
| Lifecycle status | Active, suspended, discontinued, recalled, investigational |
| Composition | Manufacturer and ingredient references |
| Controlled documents | Upload, list, download, delete |
| History | Version snapshots on update |
| Safety linkage | Cases, signals, batches, interactions reference drugs |

## 3. What "intelligence" means here

- Structured product data supports consistent case intake and signal analysis.
- Version history preserves changes to regulated product records.
- Documents keep controlled artifacts with the product.
- Cross-linking enables traceability from product → case → signal → batch → report.

## 4. Not implemented

- Live external drug databases or reference APIs.
- Automated ingredient normalization from external sources.
- AI-based product deduplication or enrichment.
- Prescription, dosage, or indication intelligence.

These are documented as planned/out of scope rather than simulated.

## 5. Data governance

- Synthetic/demo records only in this repository.
- Real deployments require validated reference sources with licensing and provenance.
- Changes to product records should follow change-control procedures.
