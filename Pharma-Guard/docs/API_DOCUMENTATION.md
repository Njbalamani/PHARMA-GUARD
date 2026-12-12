# API Documentation

Base URL (local): `http://127.0.0.1:8080/api`  
Compose: `http://localhost:18093/api`  
Swagger UI: `/swagger-ui.html` · OpenAPI JSON: `/v3/api-docs`

All endpoints except `POST /api/auth/login` require:

```http
Authorization: Bearer <jwt>
Content-Type: application/json
```

## 1. Authentication

### POST /api/auth/login

```json
{ "username": "admin", "password": "PharmaGuard#2026" }
```

Returns a JWT and user profile (username, role).

### GET /api/auth/me

Returns the current user.

### GET /api/auth/users · POST /api/auth/users

Admin-only user listing and creation.

## 2. Drugs

| Method | Path | Notes |
|---|---|---|
| GET | `/api/drugs` | Filters (name/status/etc.) supported by controller |
| GET | `/api/drugs/options` | Lightweight `{id,label}` options |
| GET | `/api/drugs/{id}` | Full detail |
| POST | `/api/drugs` | Create |
| PUT | `/api/drugs/{id}` | Update (creates version snapshot) |
| GET | `/api/drugs/{id}/versions` | Version history |
| GET | `/api/drugs/{id}/documents` | Document metadata |
| POST | `/api/drugs/{id}/documents` | Multipart upload |
| GET | `/api/drugs/documents/{documentId}/download` | Download |
| DELETE | `/api/drugs/documents/{documentId}` | Delete |

Example create:

```json
{
  "name": "Cardiozen",
  "genericName": "cardiozenium",
  "strength": "50 mg",
  "dosageForm": "Tablet",
  "classification": "PRESCRIPTION",
  "status": "ACTIVE",
  "manufacturerId": 1,
  "ingredientIds": [1, 2]
}
```

## 3. Catalog references

| Method | Path |
|---|---|
| GET / POST | `/api/manufacturers` |
| GET / POST | `/api/ingredients` |

## 4. Safety cases

| Method | Path | Notes |
|---|---|---|
| GET | `/api/cases` | List/filter |
| GET | `/api/cases/{id}` | Detail with events/assessments |
| POST | `/api/cases` | Creates `DRAFT` |
| POST | `/api/cases/{id}/events` | Add adverse event |
| POST | `/api/cases/{id}/assessments` | Add assessment |
| POST | `/api/cases/{id}/submit` | Requires ≥1 event (`422` otherwise) |
| POST | `/api/cases/{id}/start-review` | `DRAFT` → `UNDER_REVIEW` |
| POST | `/api/cases/{id}/review` | Decision `APPROVED` → approved |
| POST | `/api/cases/{id}/close` | Close case |
| POST | `/api/cases/{id}/follow-up` | Add follow-up |
| GET | `/api/cases/{id}/patient` | Sensitive; restricted role |
| GET | `/api/cases/{id}/reporter` | Sensitive; restricted role |
| GET | `/api/cases/{id}/reports` | Reports for case |

Create case example:

```json
{
  "drugId": 1,
  "caseNumber": "ICSR-2026-0001",
  "seriousness": "SERIOUS",
  "receivedDate": "2026-01-15",
  "ageGroup": "ADULT",
  "sex": "FEMALE",
  "country": "IN",
  "narrative": "Patient developed a rash after treatment."
}
```

Adverse event example:

```json
{
  "term": "Rash",
  "severity": "MODERATE",
  "seriousness": "SERIOUS",
  "outcome": "RECOVERING",
  "onsetDate": "2026-01-12",
  "description": "Generalized rash observed after dosing."
}
```

Review decision:

```json
{ "decision": "APPROVED", "comment": "Assessed and approved for reporting." }
```

## 5. Advisory AI

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/cases/{id}/ai/classify` | Suggested event category |
| POST | `/api/cases/{id}/ai/summarize` | Case summary |
| POST | `/api/cases/{id}/ai/prioritize` | Triage priority |
| POST | `/api/cases/{id}/ai/duplicates` | Duplicate screening |

Responses are advisory and include model/disclaimer metadata. They must not be treated as medical conclusions.

## 6. Signals

| Method | Path | Notes |
|---|---|---|
| POST | `/api/signals/analyze` | Run PRR/chi-square screening |
| GET | `/api/signals` | List signals |
| PATCH | `/api/signals/{id}` | Update status (`NEW`, `UNDER_REVIEW`, `CONFIRMED`, `REFUTED`, `CLOSED`) |

## 7. Batches and quality

| Method | Path | Notes |
|---|---|---|
| GET | `/api/batches` | List |
| GET | `/api/batches/{id}` | Detail + lineage |
| POST | `/api/batches` | Create |
| PATCH | `/api/batches/{id}/status` | Update status |
| POST | `/api/batches/{id}/movements` | Add movement |
| POST | `/api/batches/{id}/inspections` | Add inspection |
| POST | `/api/batches/{id}/recalls` | Add recall |
| PATCH | `/api/batches/recalls/{recallId}/status` | Update recall status |

Movement example:

```json
{ "type": "DISTRIBUTION", "location": "Regional Depot", "occurredAt": "2026-02-01T10:00:00", "notes": "Shipped to depot." }
```

Inspection example:

```json
{ "result": "PASS", "inspectedAt": "2026-02-02T09:00:00", "inspector": "QA-01", "notes": "All checks passed." }
```

Recall example:

```json
{ "classification": "CLASS_II", "reason": "Label discrepancy", "initiatedAt": "2026-02-03T08:00:00" }
```

## 8. Interactions

| Method | Path | Notes |
|---|---|---|
| GET | `/api/interactions/check` | Query drug pair, returns advisory warning |
| GET | `/api/interactions` | List curated records |
| POST | `/api/interactions` | Create record |

## 9. Reports

| Method | Path | Notes |
|---|---|---|
| GET | `/api/reports` | List |
| GET | `/api/reports/case/{caseId}` | Per case |
| POST | `/api/reports/case/{caseId}` | Create |
| PATCH | `/api/reports/{id}/status` | Controlled transition; version increments |

Report creation example:

```json
{ "type": "ICSR", "title": "Initial ICSR", "content": "Initial case report." }
```

## 10. Analytics and audit

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/analytics/dashboard` | KPIs (cases, signals, batches, avg processing days) |
| GET | `/api/analytics/trends` | Trend series |
| GET | `/api/audit` | Audit entries |

## 11. Enumerations

Seriousness `NON_SERIOUS|SERIOUS|UNKNOWN` · Severity `MILD|MODERATE|SEVERE|LIFE_THREATENING|UNKNOWN` · Outcome `RECOVERED|RECOVERING|NOT_RECOVERED|FATAL|UNKNOWN` · Causality `CERTAIN|PROBABLE|POSSIBLE|UNLIKELY|CONDITIONAL|UNASSESSABLE` · DrugStatus `ACTIVE|SUSPENDED|DISCONTINUED|RECALLED|INVESTIGATIONAL` · Classification `PRESCRIPTION|OVER_THE_COUNTER|CONTROLLED|BIOLOGIC|GENERIC|INVESTIGATIONAL` · BatchStatus `MANUFACTURED|IN_STORAGE|DISTRIBUTED|QUARANTINED|RECALLED|EXPIRED` · MovementType `MANUFACTURED|STORAGE|TRANSFER|DISTRIBUTION|RETURN|DISPOSAL` · InspectionResult `PASS|FAIL|CONDITIONAL` · RecallClassification `CLASS_I|CLASS_II|CLASS_III` · RecallStatus `INITIATED|ONGOING|COMPLETED|CANCELLED` · SignalStatus `NEW|UNDER_REVIEW|CONFIRMED|REFUTED|CLOSED` · ReportStatus `DRAFT|UNDER_REVIEW|APPROVED|SUBMITTED|ACKNOWLEDGED` · ReportType `ICSR|PSUR|DSUR|NAP|OTHER` · AgeGroup `NEONATE|PEDIATRIC|ADULT|ELDERLY|UNKNOWN` · Sex `MALE|FEMALE|OTHER|UNKNOWN`.

## 12. Errors

| Status | Meaning |
|---|---|
| 400 | Validation error / malformed request |
| 401 | Missing/invalid token |
| 403 | Insufficient role |
| 404 | Resource not found |
| 409 | Conflict / invalid state transition |
| 422 | Business rule violation (e.g., submit without events) |
| 429 | Rate limit exceeded |
| 500 | Unexpected server error |

## 13. Rate limiting

Configurable limits apply to authentication and API traffic. Exceeding a limit returns `429`.
