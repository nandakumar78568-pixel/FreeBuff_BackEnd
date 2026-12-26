# College DocVerify — User Manual

This manual explains how to use the College Document Verification System web app.
The app has two parts: the **Core API** (Spring Boot) and the **web front end** (React).

Front end code: `https://github.com/nandakumar78568-pixel/FreeBuff_frontEnd`
Back end code: `https://github.com/nandakumar78568-pixel/FreeBuff_BackEnd`

---

## 1. What the app does

The app checks college admission documents.

1. An applicant creates an application and uploads documents (marksheets, certificates, ID proof, photo, signature).
2. The system scans each file for viruses and stores it with a version number.
3. The AI service reads the file and raises advisory findings (tamper, duplicate, photo, wrong type).
4. The rule engine checks completeness, expiry and data match.
5. The system checks the source: DigiLocker, QR code, or manual review.
6. A verifier confirms or dismisses findings.
7. An admission officer approves, rejects or asks for a correction.
8. On approval, the system issues a certificate code (`DVC-...`). Anyone can check it on the public page.

---

## 2. Roles and what each role can do

| Role | Login method | Main tasks |
|---|---|---|
| **APPLICANT** | Email or mobile + OTP | Create application, upload documents, submit, link DigiLocker, give consents, see status and findings |
| **VERIFIER** | Email + password + TOTP code | Review documents, run validation, verify source, confirm/dismiss findings, request correction, resolve manual verification queue |
| **ADMISSION_OFFICER** | Email + password + TOTP code | Same as verifier, and can **approve** or **reject** an application |
| **ADMIN** | Email + password + TOTP code | Dashboard counts, rules, users list, issue AI service token, audit trail, notifications |
| **AUDITOR** | Email + password + TOTP code | Read-only: dashboard counts, rules, audit trail, notifications |

Notes:
- **TOTP** means the 6-digit code from an authenticator app (Google Authenticator, Microsoft Authenticator, Authy, etc.).
- ADMIN and AUDITOR cannot open the Documents, Upload, Analysis, Findings or Reports pages. The back end restricts those lists to APPLICANT, VERIFIER and ADMISSION_OFFICER. They use Overview and Settings.

---

## 3. Start the app on your computer

### 3.1 Start the back end

You need JDK 21, Maven 3.9+ and Docker.

```bash
cd project/college-docverify/infra
bash gen-secrets.sh                 # first time only: creates infra/.env with secrets
docker compose up -d postgres       # database on localhost:5433
cd ../services/core-api
mvn spring-boot:run                 # API on http://localhost:8080
```

If you see a port 8080 error, stop the Docker full stack and start only the database:
```bash
cd ../../infra && docker compose --profile full stop && docker compose up -d postgres
```
Or use another port: `mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8089`.

For the full stack in Docker (API, AI service, Redis, SeaweedFS, ClamAV, HTTPS proxy):
```bash
cd project/college-docverify/infra
docker compose --profile full up -d --build
```

### 3.2 Start the front end

```bash
git clone https://github.com/nandakumar78568-pixel/FreeBuff_frontEnd.git
cd FreeBuff_frontEnd
npm install
cp .env.example .env
npm run dev
```

Open **http://localhost:5173** in a browser.
The dev server sends `/api` requests to `http://localhost:8080`. Keep the back end running on port 8080.

If the back end runs on HTTPS through Caddy, open `https://localhost` (port 443) instead.

### 3.3 Demo staff accounts (dev only)

Created at start-up in the `dev` profile:

| Email | Role |
|---|---|
| `admin@college.test` | ADMIN |
| `verifier@college.test` | VERIFIER |
| `officer@college.test` | ADMISSION_OFFICER |
| `auditor@college.test` | AUDITOR |

- Password: `SEED_PASSWORD` from `infra/.env`. In older local databases the password is `Dev@12345`.
- In the `dev` profile, TOTP is not enforced. If the account has no TOTP set up, type any 6 digits (for example `000000`) in the authenticator field.

---

## 4. Open the app and sign in

1. Open http://localhost:5173.
2. The **home page** shows the platform summary. To sign in, click **Get Started** or **Sign In**.
3. On the login page, pick a tab:
   - **Staff** — for VERIFIER, ADMISSION_OFFICER, ADMIN, AUDITOR.
   - **Applicant** — for applicants.
   - **Setup 2FA** — first-time authenticator setup for staff.
4. To check a certificate without an account, click **Verify a certificate** (page `/verify`).

### 4.1 Staff sign-in

1. Click the **Staff** tab.
2. Enter email, password and the 6-digit authenticator code.
3. Click **Sign In**.
4. You go to the **Overview** page.

First-time staff (when TOTP is required, e.g. non-dev profiles):
1. Click the **Setup 2FA** tab.
2. Enter your staff email and password and click **Generate Authenticator Secret**.
3. Copy the secret key into your authenticator app (or use the `otpauth://` link).
4. Enter the 6-digit code from the app and click **Activate Authenticator**.
5. Go back to the **Staff** tab and sign in with the code.

### 4.2 Applicant sign-in (email or mobile OTP)

1. Click the **Applicant** tab.
2. Enter your email address or mobile number (for example `asha@example.com` or `+919876543210`).
3. Click **Request OTP**.
4. Get the 6-digit code:
   - In a real setup: from your email or SMS.
   - In dev: from the API log line `[DEV NOTIFIER] ... code=NNNNNN`.
5. Enter the code and click **Verify & Sign In**.
6. You go to the **Overview** page. The first sign-in with a new email creates the applicant account.

---

## 5. Pages in the app

The left sidebar has these pages:

| Page | Who can use it | What it shows |
|---|---|---|
| **Overview** | All roles | Counts, charts, recent activity, validation jobs |
| **Documents** | APPLICANT, VERIFIER, ADMISSION_OFFICER | Applications strip and document table with search, filters, sort |
| **Upload Document** | APPLICANT | Upload a file for an application |
| **Analysis** | APPLICANT, VERIFIER, ADMISSION_OFFICER | Split screen: document viewer on the left, evidence/findings/rules/decision tabs on the right |
| **Findings** | APPLICANT, VERIFIER, ADMISSION_OFFICER | List of all findings with details and verifier actions |
| **Validation Reports** | APPLICANT, VERIFIER, ADMISSION_OFFICER | Rule results per application, manual verification queue, certificate codes |
| **Settings** | All roles | Profile, theme, password (staff), consents (applicant), rules/users/audit (admin, auditor) |

Top bar:
- **Search box** (`Ctrl+K` or `⌘K`): jumps to Documents with the search text.
- **Theme button**: switch dark/light mode.
- **Bell**: notifications. Only ADMIN and AUDITOR can load the list.
- **Role chip**: opens Settings.
- **Sign out**: at the bottom of the sidebar.

---

## 6. Applicant steps

### 6.1 Create an application

1. Open **Documents**.
2. Click **New Application**.
3. Pick a category and the year, then confirm.
4. The application starts in status **DRAFT**.

### 6.2 Upload documents

1. Click **Upload Document** (from Overview, Documents, or the sidebar).
2. Pick the **Target Application**. Only DRAFT or CORRECTION_REQUESTED applications can take uploads.
3. Pick the **Document Type**:
   - Marksheets, degree/diploma/transfer certificate, entrance score card → source check by DigiLocker. PDF, JPG or PNG.
   - Community/income certificate, ID proof → source check by QR. PDF, JPG or PNG.
   - Photo, signature → manual check. **JPG or PNG only** (no PDF).
4. Drag the file into the box, or click the box to choose a file.
5. File rules:
   - Maximum size: **5 MB**.
   - Types: PDF, JPG, PNG (see type rules above).
   - No password-protected PDFs.
   - Each file is virus-scanned. If a virus is found, the upload is rejected.
   - If you upload the same document type again, the app saves it as the next version (`v2`, `v3`, ...).
6. Click **Upload Document**.
7. After success, click **Open in Analysis** to view the file.

### 6.3 Submit the application

1. Open **Documents**.
2. Find your application card.
3. Click **Submit** (shown when status is DRAFT or CORRECTION_REQUESTED).
4. The application moves to the processing and review queue.

### 6.4 Link DigiLocker (optional)

1. In **Documents**, click **Link DigiLocker**.
2. A new tab opens the DigiLocker consent page.
3. Give consent. The callback page shows the result.
4. Later, a verifier starts source verification on the marksheet. The system compares the issued copy with your upload.

### 6.5 Give or withdraw consent

1. Open **Settings** → **Privacy Consents**.
2. For each purpose (Admission Processing, DigiLocker Fetch, Communications), click **Grant Consent** or **Withdraw**.

### 6.6 See results and correction requests

- **Documents**: status of each document and application.
- **Analysis** → choose an application → **Fields / Findings / Rules / Decision** tabs.
- If a verifier asks for a correction, the application status becomes **CORRECTION_REQUESTED**. Open the application, upload the fixed document (new version), then click **Submit** again.
- When approved, the certificate code appears in **Validation Reports**.

---

## 7. Verifier steps

### 7.1 Inspect a document

1. Open **Analysis**.
2. Choose an application from the drop-down, or pick a document from **Documents**.
3. Choose a document pill (one per document type) and, if there are many versions, a version (`v1`, `v2`).
4. The left side shows the PDF/image with page controls and zoom. Evidence boxes are drawn on the page.
5. The right side has four tabs:
   - **Fields** — extracted values with confidence and page (from finding evidence). Click a row to jump to the page and box.
   - **Findings** — findings for this document. Each shows severity, status, reason and review note.
   - **Rules** — validation result for each rule (Passed, Failed, N/A).
   - **Decision** — decision form and decision history.

### 7.2 Run validation

1. Click **Run Validation** at the top.
2. Wait while the system checks all active rules.
3. A progress bar shows the result: rules evaluated, failed rules, findings.
4. Refresh the report in **Rules** and in **Validation Reports**.

### 7.3 Verify the source

1. Select the document.
2. Click **Verify Source**.
3. A check starts in the background: DigiLocker, QR or manual.
4. Possible document statuses:
   - `VERIFIED` — source accepted the document.
   - `MISMATCH_DETECTED` — source copy differs.
   - `EXPIRED` — document is expired.
   - `MANUAL_REVIEW_REQUIRED` — needs a human check.
   - `SOURCE_UNAVAILABLE` — the source could not be reached.

### 7.4 Confirm or dismiss a finding

1. Open **Findings** or the **Findings** tab in Analysis.
2. Select a finding with status `OPEN`.
3. Read the reason and evidence.
4. Type a **comment** (required).
5. Click **Confirm Finding** (or **Confirm Anomaly**) or **Dismiss Finding** (or **Dismiss**).
6. Only the verifier can do this. A finding can be changed only while it is `OPEN`.

Notes:
- Findings are **advisory**. They do not approve or reject an application by themselves.
- The `SUPERSEDED` tab is always empty. The back end has no such status yet.

### 7.5 Resolve manual source checks

1. Open **Validation Reports**.
2. Scroll to **Manual Source Verification Queue**.
3. For each open request:
   - Pick the result: `VERIFIED`, `MISMATCH_DETECTED` or `EXPIRED`.
   - Type a note (required).
   - Click **Resolve Manual Check**.

### 7.6 Request a correction

1. In **Analysis** → **Decision** tab, pick **Request Correction**.
2. Set a deadline (optional).
3. Type the reason (required).
4. Click **Submit Decision**.

Only an **ADMISSION_OFFICER** can select **Approve Application** or **Reject Application**.

---

## 8. Admission officer steps

1. Review the application like a verifier: run validation, verify source, check findings.
2. Open **Analysis** → **Decision** tab.
3. Pick **Approve Application** or **Reject Application**.
4. Type the reason (required).
5. Click **Submit Decision**.
6. For **Approve**, the system generates a certificate code (`DVC-` + 16 hex characters). It appears in **Validation Reports** and in the decision history.

You can also **Request Correction** with a deadline.

---

## 9. Admin steps

Open **Settings & Governance**:

- **Profile / Appearance** — view your details, switch dark or light mode.
- **Change Password** — enter current and new password, click **Update Password**.
- **Compliance Validation Rules** — list of rules with code, name, type, severity and version. Admin can also click **Issue AI Service Token** to create a one-time token for the AI service. Copy it at once; it is shown only once.
- **Directory Users** — user list with role, 2FA state and status.
- **Insert-Only Audit Trail** — latest 15 audit events (action, entity, role, details, time). Rows cannot be changed or deleted.

Top bar **Bell** shows the latest notifications (email/SMS outbox) for ADMIN and AUDITOR.

Use **Overview** for dashboard counts: total applications, pending reviews, manual queue, findings by severity.

---

## 10. Auditor steps

- **Overview** — dashboard counts.
- **Settings** — rules list and audit trail (read only).
- **Bell** — notifications list.

Auditor cannot upload, edit or decide anything.

---

## 11. Public certificate check (no login)

1. Open http://localhost:5173/verify, or click **Verify Certificate** on the home page or login page.
2. Enter the code, for example `DVC-0123456789ABCDEF`.
3. Click **Verify Code**.
4. If the code is valid, the page shows:
   - Holder name (masked)
   - Category
   - Admission year
   - Issue date
   - Status
5. If the code is wrong, the page shows **Certificate not verified**.

---

## 12. Common problems

| Problem | What to do |
|---|---|
| Login page says "Cannot reach API" or network error | Check that the Core API runs on `http://localhost:8080`. Check `.env` in the front end. |
| Staff sign-in fails with "Authenticator setup required" | Your account needs TOTP. Use the **Setup 2FA** tab first. |
| Staff sign-in fails with invalid credentials | Check email and password. In dev, the password is `Dev@12345` on older databases, or `SEED_PASSWORD` in `infra/.env` on a fresh database. |
| Applicant OTP does not arrive | In dev, read the API log for `[DEV NOTIFIER] ... code=`. In production, check the email/SMS settings. |
| Upload rejected: file too large | The limit is 5 MB. Reduce the file size. |
| Upload rejected: type not allowed | Photo and signature must be JPG or PNG. Other documents allow PDF, JPG or PNG. |
| Upload rejected: malware detected | The file has a virus. Remove it from your computer and use a clean file. |
| Upload rejected: scanner unavailable (503) | The virus scanner is down. Ask the administrator to start ClamAV. |
| Admin/Auditor sees "role cannot list documents" | This is correct. The back end restricts those pages to APPLICANT, VERIFIER and ADMISSION_OFFICER. |
| Download link expired (403) | Download links are short-lived (default 5 minutes). Click download again to get a new link. |
| Documents page is empty | For an applicant: create an application and upload documents. For staff: wait for applicants to upload, then click **Refresh**. |
| No findings shown | Click **Run Validation** on the application in **Analysis**. |

---

## 13. Quick checklist

**Applicant:** Sign in → create application → upload all documents → submit → answer correction requests → check approval and certificate code.

**Verifier:** Open Analysis → Run Validation → Verify Source → Confirm/Dismiss findings → resolve manual queue → request correction if needed.

**Admission Officer:** Same as verifier → record Approve or Reject with a reason → share the certificate code.

**Admin / Auditor:** Overview for counts → Settings for rules, users, audit trail → Bell for notifications.
