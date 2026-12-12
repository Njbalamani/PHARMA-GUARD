# Database Design

## 1. Overview

The backend uses JPA entities persisted to PostgreSQL (Docker) or H2 (local/test). Names below are logical names; see the entity classes under `backend/src/main/java/com/pharmaguard/api/domain` for exact mappings.

## 2. Core entities

| Entity | Purpose | Key relationships |
|---|---|---|
| `User` | Authentication and role | Role, audit actor |
| `Drug` | Product master | Versions, documents, batches, cases |
| `DrugVersion` | Historical product snapshot | Belongs to Drug |
| `DrugDocument` | Controlled document metadata | Belongs to Drug |
| `Manufacturer` | Manufacturer reference | Referenced by Drug |
| `Ingredient` | Ingredient reference | Referenced by Drug |
| `SafetyCase` | ICSR-style case | Events, assessments, reports, follow-up |
| `AdverseEvent` | Event details | Belongs to SafetyCase |
| `Assessment` | Causality/severity assessment | Belongs to SafetyCase |
| `Batch` | Manufacturing batch | Movements, inspections, recalls |
| `BatchMovement` | Supply-chain movement | Belongs to Batch |
| `Inspection` | Quality inspection | Belongs to Batch |
| `Recall` | Recall record | Belongs to Batch |
| `Signal` | Detected safety signal | Drug/event pattern, status |
| `DrugInteraction` | Curated interaction record | Drug pair, evidence, severity |
| `RegulatoryReport` | Report workflow record | Belongs to SafetyCase |
| `AuditLog` | Governance trail | Actor, action, entity, timestamp |

## 3. Relationship diagram

```mermaid
erDiagram
    USER ||--o{ AUDIT_LOG : performs
    DRUG ||--o{ DRUG_VERSION : has
    DRUG ||--o{ DRUG_DOCUMENT : has
    DRUG ||--o{ BATCH : produces
    DRUG ||--o{ SAFETY_CASE : involves
    DRUG }o--|| MANUFACTURER : manufactured_by
    DRUG }o--o{ INGREDIENT : contains
    SAFETY_CASE ||--o{ ADVERSE_EVENT : includes
    SAFETY_CASE ||--o{ ASSESSMENT : assessed_by
    SAFETY_CASE ||--o{ REGULATORY_REPORT : produces
    BATCH ||--o{ BATCH_MOVEMENT : moves
    BATCH ||--o{ INSPECTION : inspected_by
    BATCH ||--o{ RECALL : recalled_by
    DRUG ||--o{ DRUG_INTERACTION : interacts
    DRUG ||--o{ SIGNAL : flagged_in
```

## 4. Workflow state fields

| Entity | State field | Values |
|---|---|---|
| SafetyCase | status | DRAFT → UNDER_REVIEW → APPROVED → CLOSED |
| RegulatoryReport | status | DRAFT → UNDER_REVIEW → APPROVED → SUBMITTED → ACKNOWLEDGED |
| Signal | status | NEW, UNDER_REVIEW, CONFIRMED, REFUTED, CLOSED |
| Batch | status | MANUFACTURED, IN_STORAGE, DISTRIBUTED, QUARANTINED, RECALLED, EXPIRED |
| Recall | status | INITIATED, ONGOING, COMPLETED, CANCELLED |

## 5. Sensitive fields

- Patient and reporter identifiers are stored encrypted at rest in the model layer.
- Read access is restricted to elevated roles via dedicated endpoints (`/api/cases/{id}/patient`, `/api/cases/{id}/reporter`).
- Audit records capture access to sensitive workflows.

## 6. Demo data

A synthetic `DemoDataInitializer` seeds users, drugs, cases, batches, and signals for local/demo use. It is not real patient or product data.

## 7. Migrations and schema

JPA schema generation is used for development profiles. For production, adopt a managed migration approach (for example Flyway/Liquibase) and review indexes, constraints, and data-retention policy before handling real data.
