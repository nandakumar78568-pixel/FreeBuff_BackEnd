# ADR 0004: Source verification (providers, DigiLocker, QR, manual queue, retry, circuit breaker)

Status: accepted (Phase 2 slice). Source: sections 2, 4, 5 and 6 of the architecture document.

## What was added

- `verification` module: `verification_requests` table, the `VerificationProvider` port, three
  adapters (DigiLocker, QR, Manual), retry and circuit breaker around external calls, and the
  manual confirmation queue.
- `V7__verification_requests.sql`: one table for request state, answer, attempts and manual
  resolution (`resolved_by`, `resolved_at`).
- AI service: `app/extraction.py` reads a `QR: DVQR.<payload>.<signature>` line into the
  extracted field `qrCode`.

## Provider port

```
VerificationProvider
  name()                    -> "DIGILOCKER" | "QR" | "MANUAL"
  supports(DocumentType)    -> routing by document type
  verify(VerificationContext) -> VerificationResult(status, sourceRef, detail, attempts)
```

`StartVerification` picks the first provider that supports the document type; `MANUAL` is the
fallback. Results use the document statuses from the architecture document: VERIFIED,
MISMATCH_DETECTED, EXPIRED, SOURCE_UNAVAILABLE, MANUAL_REVIEW_REQUIRED.

| Provider | Document types | Behaviour |
|---|---|---|
| `DIGILOCKER` | TENTH_MARKSHEET, TWELFTH_MARKSHEET, DEGREE_CERTIFICATE, DIPLOMA_CERTIFICATE, TRANSFER_CERTIFICATE, ENTRANCE_SCORE_CARD | Real API Setu requester OAuth flow (v1.12): needs an active `DIGILOCKER_FETCH` consent and a linked DigiLocker account. Lists issued documents, matches the uploaded document type by name/doctype keywords, downloads the issued copy (`/public/oauth2/1/file/{uri}`) and compares its sha256 with the uploaded file: same => VERIFIED with the DigiLocker URI as source ref; different, empty or no match => MANUAL_REVIEW_REQUIRED. Refreshes an expired access token with the stored refresh token. HTTP 5xx/429/timeouts are retried and trip the circuit; 4xx is a final SOURCE_UNAVAILABLE without retry. Without client credentials: SOURCE_UNAVAILABLE. |
| `QR` | COMMUNITY_CERTIFICATE, INCOME_CERTIFICATE, ID_PROOF | Reads `qrCode`. Format `DVQR.<base64url(json)>.<base64url(HMAC-SHA256(secret, "DVQR."+payload))>`, json `{docType,name,dob}`. Bad signature, wrong type or holder mismatch => MISMATCH_DETECTED. No QR on the document => MANUAL_REVIEW_REQUIRED. |
| `MANUAL` | PHOTO, SIGNATURE (and fallback) | Always MANUAL_REVIEW_REQUIRED: the case waits in the manual queue for a reviewer. |

## Real DigiLocker consent flow

`digilocker_links` (`V9__digilocker_links.sql`) stores one row per consent attempt: one-time
`state`, PKCE `code_verifier`, status (PENDING, LINKED, FAILED), and the encrypted access and
refresh tokens (AES-GCM via `TOTP_KEY`).

| Method | Path | Who | Answer |
|---|---|---|---|
| POST | `/api/v1/digilocker/links` | applicant | 201 `{id, authorizeUrl, expiresAt}`; state and PKCE verifier stored (15 min) |
| GET | `/api/v1/digilocker/callback?code=&state=` | public (DigiLocker redirect) | small HTML page, 200 on success, 400 on failure |

The callback exchanges the code at `POST {apiBaseUrl}/public/oauth2/1/token` (HTTP Basic
`clientId:clientSecret`, form fields `code`, `grant_type=authorization_code`, `redirect_uri`,
`code_verifier`), stores the tokens encrypted, marks the link LINKED, records the
`DIGILOCKER_FETCH` consent (`GrantConsent.grantFromDigiLocker`, notice `digilocker-oauth`) and
audits `DIGILOCKER_LINKED`. The state value is the only authorisation on the public callback;
error text from the query is never echoed into the HTML page.

The provider uses `DigiLockerGateway` (port) implemented by `HttpDigiLockerGateway`:
`GET /public/oauth2/2/files/issued` (list) and `GET /public/oauth2/1/file/{uri}` (download),
both with the Bearer access token. Tokens are never logged. Registration steps and endpoint
sources: `docs/registration-digilocker.md`.

## Async flow

`POST /documents/{id}/verification-requests` saves a PENDING row, audits `VERIFICATION_REQUESTED`
and publishes `VerificationRequestedEvent`. `VerificationRequestListener` runs after commit;
`VerificationRunner` loads the facts in one short transaction, calls the provider OUTSIDE any
transaction (so retries, timeouts and circuit state never hold a DB connection), then stores the
answer, moves the document status and audits `VERIFICATION_COMPLETED`.

## Retry and circuit breaker

`ProviderCallGuard` is a small own implementation (no extra dependency), one circuit per provider:

- A call is tried up to `max-attempts` (default 3) with a growing wait (`backoff-ms` * attempt).
- After `failure-threshold` (default 3) failed calls in a row the circuit opens for `open-seconds`
  (default 30). Calls then fail at once with `SOURCE_UNAVAILABLE` and `attempts: 0`; the provider
  gets no traffic.
- After the cooldown one trial call is allowed: success closes the circuit, failure reopens it.
- The number of attempts is saved on the request and returned in `attempts`.

## Endpoints

| Method | Path | Who | Answer |
|---|---|---|---|
| POST | `/api/v1/documents/{id}/verification-requests` | verifier, admission officer | 202 + `Location: /api/v1/verification-requests/{id}` |
| GET | `/api/v1/verification-requests/{id}` | applicant owner, verifier, admission officer | 200 request state and result |
| GET | `/api/v1/verification-requests?status=...&page=&size=` | verifier, admission officer | 200 paged list; `status=MANUAL_REVIEW_REQUIRED` is the manual queue |
| PATCH | `/api/v1/verification-requests/{id}` | verifier, admission officer | 200 after a manual check; body `{status, note}` |

`PATCH` accepts `status` VERIFIED, MISMATCH_DETECTED or EXPIRED and a required `note` (max 1000).
The request must be in MANUAL_REVIEW_REQUIRED, else 409. The note is added to `detail`, the
document status moves to the chosen status, and the action is audited as
`MANUAL_VERIFICATION_RESOLVED`.

## Configuration

| Setting | Env | Effect |
|---|---|---|
| `docverify.verification.digilocker.api-base-url` | `DIGILOCKER_API_BASE_URL` | DigiLocker host; default `https://api.digitallocker.gov.in` |
| `docverify.verification.digilocker.client-id` | `DIGILOCKER_CLIENT_ID` | API Setu requester client ID |
| `docverify.verification.digilocker.client-secret` | `DIGILOCKER_CLIENT_SECRET` | API Setu requester client secret |
| `docverify.verification.digilocker.redirect-uri` | `DIGILOCKER_REDIRECT_URI` | Registered callback URI, for example `https://<api-host>/api/v1/digilocker/callback` |
| `docverify.verification.digilocker.connect-timeout-ms` / `read-timeout-ms` | - | HTTP timeouts (2000 / 4000) |
| `docverify.verification.qr.secret` | `QR_SECRET` | HMAC secret for DVQR codes; at least 32 characters in production; empty: SOURCE_UNAVAILABLE |
| `docverify.verification.retry.max-attempts` / `backoff-ms` | - | retry (3 / 200) |
| `docverify.verification.circuit.failure-threshold` / `open-seconds` | - | circuit breaker (3 / 30) |

## Choices and limits

- Circuit state is in memory per API instance. With several API containers each has its own
  circuit; for shared state move it to Redis or the database.
- The DigiLocker flow follows the published Requester API specification v1.12. API Setu assigns
  the API version and host during onboarding; check them after approval and change
  `HttpDigiLockerGateway` only if your client gets a different specification.
- Issued document names and doctype codes differ per issuer. `DigiLockerProvider.KEYWORDS` maps a
  document type to words in the issued name/doctype; tune it with real accounts.
- A downloaded issued copy that differs from the uploaded file goes to the manual queue (scans
  and formats can differ). No revocation/validity status endpoint exists in the requester spec.
- The QR signature scheme is our own (`DVQR.` + HMAC-SHA256) for certificates the college can
  validate; state portals with a different QR format keep the document in the manual queue
  (MISMATCH_DETECTED for a bad signature).
- Retry and the provider call run in the request thread that handled the after-commit event, so
  `POST` returns 202 before the call starts; the result is visible on `GET`.
- An AI result post clash (HTTP 412 stale version) is retried by the AI service, and the AI service
  sends results one at a time so parallel document jobs do not fight over the application row.
