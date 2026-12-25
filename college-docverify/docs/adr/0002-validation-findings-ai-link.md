# ADR 0002: Validation rule engine, findings and the AI service link

Status: accepted (Phase 2 slice). Source: sections 4, 5, 7 and 8 of the architecture document.

## What was added

- `validation` module: versioned `rules` (data, not code), `RuleEngine` with one evaluator per rule type
  (REQUIRED_DOCUMENT, MISSING_FIELD, DOCUMENT_EXPIRY, CROSS_DOCUMENT_MATCH), `validation_runs`,
  `validation_results`, the validation report, and the AI service client.
- `findings` module: advisory findings with evidence, `GET /applications/{id}/findings` and
  `PATCH /findings/{id}` (verifier confirms or dismisses, comment required). Findings never change
  an application status.
- `documents` module: `extracted_fields` (field, value, confidence, page, box) and a status update.
- `V5__rules_validation_findings.sql`: tables and starter rules (placeholders for the college).

## Endpoints

| Method | Path | Who |
|---|---|---|
| POST | `/api/v1/applications/{id}/validation-runs` | applicant owner, verifier, admission officer |
| GET | `/api/v1/validation-runs/{id}` | applicant owner, verifier, admission officer |
| GET | `/api/v1/applications/{id}/validation-report` | applicant owner, verifier, admission officer |
| GET | `/api/v1/rules` | admin, auditor |
| POST / PUT | `/api/v1/rules`, `/api/v1/rules/{code}` | admin (new version; old one stays inactive) |
| GET | `/api/v1/applications/{id}/findings` | applicant owner, verifier, admission officer |
| PATCH | `/api/v1/findings/{id}` | verifier (comment required, only while OPEN) |
| POST | `/api/v1/service-tokens` | admin (issues a token with role `SERVICE`) |

## Link to the AI service

Internal contract (service token with role `SERVICE` only):

```
Core API -> AI service:   POST {docverify.ai.base-url}/internal/v1/analysis-jobs
  body: {jobId, applicationId, documentId, documentType, versionId, versionNo,
         storageKey, mime, sha256, contentUrl}
  answer: 202

AI service -> Core API:   GET  {core-base-url}/internal/v1/documents/{documentId}/content?version=n
AI service -> Core API:   POST /internal/v1/analysis-results
  body: {jobId, applicationId, documentId, detectedType, documentStatus,
         fields: [{field, value, confidence, page, box}]}
  answer: 200 {documentId, fieldsStored, validationRunId}
```

Flow: `SubmitApplication` publishes `ApplicationSubmittedEvent`; `ValidationTriggerListener` runs after
commit: it runs the rules (first report), then sends one job per current document file.
When the AI service posts a result, the Core API stores the fields, updates the document status,
raises an advisory finding if the detected type differs, and runs the rules again.
A down AI service or a timeout returns a rejected result and an audit row; it never fails the submission.

## AI service (`services/ai-service`, FastAPI)

- `POST /internal/v1/analysis-jobs` accepts a job with the service token and answers 202.
  A background task downloads `contentUrl` with the same token (checks sha256), reads PDF text with
  `pypdf`, finds a few labelled fields (name, date of birth, valid until) and a document type, then
  posts to `/internal/v1/analysis-results`.
- Placeholder extraction, not a real ML model: it reads the PDF text layer only. Image files get one
  field `textDetected=false`.
- The service keeps no state and no database. It rejects a missing or wrong token with 401.

## Choices

- Rules live in `validation` (the engine needs them) instead of `checklist`; the checklist stays the
  per-category required-document list.
- Rule params and finding evidence are stored as JSON text so the schema stays simple and Hibernate
  validation does not depend on a JSON library version.
- `POST /validation-runs` returns 202 with a Location; the run is evaluated inside the request for now.
- The after-commit trigger runs the rules in a NEW transaction (`REQUIRES_NEW`), because the finished
  submit transaction is still bound to the thread and would fail with "No active transaction".
- `FindingRecorder` skips a draft that matches an OPEN finding (category, document, reason), so
  repeated runs after each AI result do not pile up copies.
