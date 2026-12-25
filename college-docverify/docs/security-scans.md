# Security scans (free tools only)

Last local run: 2026-12-25. All tools are free and open source.

| Tool | What it checks | Command |
|---|---|---|
| pip-audit | Python packages (AI service) | `docker run --rm -v "$(pwd)/services/ai-service:/src:ro" python:3.12-slim sh -c "pip install -q pip-audit && pip-audit -r /src/requirements.txt"` |
| Trivy (fs) | Python dependencies, secrets, Dockerfile in `services/ai-service` | `docker run --rm -v trivy-cache:/root/.cache/trivy -v "$(pwd)/services/ai-service:/scan:ro" aquasec/trivy:latest fs --scanners vuln,secret,misconfig --severity HIGH,CRITICAL /scan` |
| Trivy (image) | OS and library packages in the AI image | `docker run --rm -v trivy-cache:/root/.cache/trivy -v /var/run/docker.sock:/var/run/docker.sock aquasec/trivy:latest image --severity HIGH,CRITICAL college-docverify-freebuff-ai-service:latest` |
| CodeQL | Java code (GitHub Actions, free for public repos) | `.github/workflows/security.yml` |
| OWASP ZAP baseline | Running HTTP API (headers, misconfig) | `docker run --rm -v "<reports>:/zap/wrk:rw" zaproxy/zap-stable zap-baseline.py -t http://host.docker.internal:8080/actuator/health -r zap-core.html -J zap-core.json -w zap-core.md` (use `-t http://host.docker.internal:8000/docs` for the AI service) |
| OWASP ZAP API scan | Core API endpoints from the OpenAPI contract | `MSYS_NO_PATHCONV=1 docker run --rm -v "<reports>:/zap/wrk:rw" -v "<repo>/docs:/zap/spec:ro" zaproxy/zap-stable zap-api-scan.py -t /zap/spec/openapi.yaml -f openapi -O http://host.docker.internal:8080 -r zap-api.html -J zap-api.json -w zap-api.md` |

Java dependencies: Trivy `fs` resolves `pom.xml` through Maven Central. On the local machine Maven
Central rate-limited that lookup (HTTP 429), so the Java scan runs in CI instead (`.github/workflows/security.yml`);
the SQL/Java code is checked by CodeQL and the unit, architecture and integration tests.

## Results on 2026-12-25

* pip-audit: after upgrading `fastapi` 0.168.4, `starlette`, `pillow` 13.0.0, `pypdf` 7.4.2,
  `celery` 5.7.0, `redis` 8.2.1, `uvicorn` 0.58.0, `httpx` 0.29.0, `pypdfium2` 5.16.0,
  `opencv-python-headless` 5.1.0.95, `numpy` 2.5.5: **1 advisory**, `pillow 13.0.0`
  CVE-2026-137940, **no fix version published yet**. Track it and upgrade Pillow when a fixed
  release appears. CI ignores this single advisory by id with a comment.
* Trivy fs (`services/ai-service`): **0** HIGH/CRITICAL vulnerabilities, secrets or
  misconfigurations.
* Trivy image (AI image, `python:3.12-slim` + `tesseract-ocr` + `libglib2.0-0` + `libgomp1`):
  HIGH/CRITICAL advisories in base OS packages (`tesseract-ocr` 5.5.0, `util-linux` 2.41.5) with
  no fixed package in Debian 13 yet. The container runs as non-root user `app` (uid 10001).
  CI scans the image with `--ignore-unfixed`; rebuild the image regularly to pick up fixed packages.
* Secrets: no secrets found in the scanned tree. Dev secrets are no longer in the repository:
  `bash infra/gen-secrets.sh` writes strong random values to gitignored `infra/.env`; production
  injects `JWT_SECRET`, `TOTP_KEY`, `QR_SECRET`, `DB_*`, `S3_*`, `AI_SERVICE_TOKEN` from the
  environment (`application-prod.yml` defaults storage to `s3` and ClamAV to on). Rotation plan:
  `docs/secrets-rotation.md`.
* OWASP ZAP baseline and API scan (live compose stack, `zaproxy/zap-stable`):
  * Core API baseline (`/actuator/health`): **0 FAIL, 1 WARN, 67 PASS**. The WARN is
    `Non-Storable Content` (10049): responses send `Cache-Control: no-store`, which is intended
    for health and auth answers.
  * AI service baseline (`/docs`): **0 FAIL, 6 WARN, 62 PASS**. All warnings are on the FastAPI
    Swagger UI page (CDN JS without SRI, CSP `style-src 'unsafe-inline'`, COEP header missing,
    warnings about a modern web page and no-store). The page is a dev tool; keep port 8000
    private in production.
  * Core API OpenAPI API scan (all endpoints, unauthenticated): **0 FAIL, 2 WARN, 119 PASS**.
    WARNs are on `GET /api/v1/digilocker/callback`: HTML content type (it is a browser page by
    design) and CSP `script-src 'unsafe-inline'` (the shared policy allows Swagger UI in dev;
    springdoc is disabled in the `prod` profile).
  * Before the scan, the Core API and AI service had no CSP, Referrer-Policy,
    Permissions-Policy or Cross-Origin headers, and the AI service sent `Server: uvicorn`.
    These are fixed (ADR 0008); the scan was rerun after the fix.
  * Limits: unauthenticated scans only (no staff/applicant test account context); active
    scanning is off (baseline/API default).

## Rules

* Never add a paid scanner or a service that needs a paid key (for example an NVD API key).
* Run pip-audit and Trivy on every pull request (CI) and once a week (schedule in the workflow).
* A new HIGH or CRITICAL finding must be fixed or written down here with a date and a plan.
