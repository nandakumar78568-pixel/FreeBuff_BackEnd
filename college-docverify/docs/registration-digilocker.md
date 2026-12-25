# Registration: DigiLocker / API Setu (free, requester role)

DigiLocker's API Setu onboarding is free. The college acts as a **Requester**: it asks the
applicant to approve document access on DigiLocker, then reads the applicant's issued documents.
Only the college can sign up, because API Setu checks the organisation. Store credentials in
environment variables or a secret store, never in git.

## 1. Register on API Setu

1. Create a partner account on the API Setu partner portal: <https://partners.apisetu.gov.in/>.
   Use the official college email address and the authorised representative.
2. Apply as a **Requester** and describe the use case: "admission document verification with the
   applicant's consent". Select the DigiLocker Requester API.
3. Submit the organisation documents that API Setu asks for (for example authority letter,
   organisation PAN or registration certificate, proof of identity of the signatory). The Partner
   FAQ and the onboarding SOP list examples:
   - <https://wb.digilocker.gov.in/web/partners/partner-faq>
   - <https://cf-media.api-setu.in/resources/Partners-SOP.pdf>
4. Wait for approval (vetting, use-case review, agreement). Test-only access is not given for
   temporary use, so plan the go-live date.
5. After approval, open the requester setup page: <https://wb.digilocker.gov.in/web/partners/requesters>.
   Register the callback (redirect) URI exactly:
   ```
   https://<your-api-host>/api/v1/digilocker/callback
   ```
   API Setu gives you a **client ID** and **client secret**.

## 2. Configure the Core API

| Env | Meaning |
|---|---|
| `DIGILOCKER_CLIENT_ID` | Client ID from API Setu |
| `DIGILOCKER_CLIENT_SECRET` | Client secret from API Setu |
| `DIGILOCKER_REDIRECT_URI` | Must match the registered callback URI exactly |
| `DIGILOCKER_API_BASE_URL` | Optional. Default `https://api.digitallocker.gov.in`. Set it only if API Setu tells you to use another host (for example a host for your approved client) |

All three of client ID, client secret and redirect URI must be set. Without them
`POST /api/v1/digilocker/links` answers 503 and the DigiLocker provider returns
`SOURCE_UNAVAILABLE`; documents go to the manual queue.

The callback URI must be reachable from the applicant's browser over HTTPS and must be allowed
in `WEB_ORIGIN` / proxy settings. The endpoint is public on purpose: DigiLocker redirects the
browser there without a bearer token, and the one-time `state` value authorises the call.

## 3. How the flow works (code)

Based on the published API Setu Requester API specification v1.12:
<https://cf-media.api-setu.in/resources/Requester-APISpecification-V1_12.pdf>.

1. **Applicant starts the link** (authenticated, role APPLICANT):
   `POST /api/v1/digilocker/links` → 201 `{id, authorizeUrl, expiresAt}`.
   The API makes a random one-time `state` and a PKCE `code_verifier`, stores them in
   `digilocker_links` (status `PENDING`, valid 15 minutes) and builds:
   ```
   GET {apiBaseUrl}/public/oauth2/1/authorize
     ?response_type=code&client_id=..&redirect_uri=..&state=..
     &code_challenge=<S256 of verifier>&code_challenge_method=S256&purpose=educational
   ```
2. **Applicant approves** on DigiLocker. DigiLocker redirects the browser to
   `GET /api/v1/digilocker/callback?code=..&state=..` (or `?error=..`).
3. **Callback** finds the pending row by `state`, exchanges the code
   (`POST {apiBaseUrl}/public/oauth2/1/token`, HTTP Basic client id and secret, form fields
   `code`, `grant_type=authorization_code`, `redirect_uri`, `code_verifier`), stores the
   access and refresh tokens encrypted (AES-GCM via `TOTP_KEY`), marks the row `LINKED`, records
   the `DIGILOCKER_FETCH` consent and audits `DIGILOCKER_LINKED`. The browser gets a small HTML
   page (200 on success, 400 on failure).
4. **Verification** (`POST /api/v1/documents/{id}/verification-requests` by a verifier or
   admission officer) uses `DigiLockerProvider`:
   - lists issued documents: `GET {apiBaseUrl}/public/oauth2/2/files/issued` (Bearer token);
   - picks the issued document whose name or doctype matches the uploaded document type
     (keywords in `DigiLockerProvider.KEYWORDS`);
   - downloads the issued copy: `GET {apiBaseUrl}/public/oauth2/1/file/{uri}`;
   - compares its sha256 with the uploaded file:
     same → `VERIFIED` (source ref = DigiLocker URI), different or empty → manual queue,
     no matching issued document → manual queue.
   If the access token is expired but the refresh token is valid, the provider refreshes it
   (`grant_type=refresh_token`) and saves the new tokens. If the DigiLocker consent time is over,
   the applicant must link again.

## 4. What to check after onboarding

- API Setu confirms the API version and host assigned to your client. The code follows v1.12
  (`/public/oauth2/1/authorize`, `/public/oauth2/1/token`, `/public/oauth2/2/files/issued`,
  `/public/oauth2/1/file/{uri}`). If your client gets another specification version, change
  `HttpDigiLockerGateway` only.
- API Setu did not show a general sandbox host for requesters in the public documents; ask the
  onboarding team what test setup applies to your client.
- Issued document names and doctype codes differ per issuer. Test with real accounts and tune
  `KEYWORDS` in `DigiLockerProvider` if a document falls to the manual queue.
- A file that differs from the uploaded copy goes to manual review on purpose (scans and
  re-downloads can differ). A verifier resolves it with `PATCH /api/v1/verification-requests/{id}`.

## 5. Free

API Setu / DigiLocker registration has no fee. The code uses plain HTTPS calls; no paid library.
