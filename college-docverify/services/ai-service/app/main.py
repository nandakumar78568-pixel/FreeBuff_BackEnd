"""AI analysis service for the College Document Verification System.

It is stateless and only accepts a service token (role SERVICE):
- POST /internal/v1/analysis-jobs   receive one job per document and return 202
- the Celery worker (or a background task when there is no broker) fetches the file from the
  Core API, runs OCR and the image checks, and posts /internal/v1/analysis-results
"""

import hmac
import logging
from typing import Any

from fastapi import BackgroundTasks, Depends, FastAPI, Header, HTTPException, Request, status
from pydantic import BaseModel

from .config import settings
from .pipeline import run_job
from .tasks import process_document

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s [%(name)s] %(message)s")
log = logging.getLogger("ai-service")

app = FastAPI(title="docverify-ai-service", version="0.2.0")

# Security headers for every answer. The policy still allows the /docs page assets (dev only).
SECURITY_HEADERS = {
    "Content-Security-Policy": (
        "default-src 'self'; script-src 'self' https://cdn.jsdelivr.net; "
        "style-src 'self' 'unsafe-inline' https://cdn.jsdelivr.net; img-src 'self' data:; "
        "frame-ancestors 'none'; base-uri 'none'; form-action 'none'"
    ),
    "X-Content-Type-Options": "nosniff",
    "X-Frame-Options": "DENY",
    "Referrer-Policy": "no-referrer",
    "Permissions-Policy": "camera=(), microphone=(), geolocation=(), payment=()",
    "Cache-Control": "no-store",
    "Cross-Origin-Resource-Policy": "same-origin",
    "Cross-Origin-Opener-Policy": "same-origin",
}


@app.middleware("http")
async def add_security_headers(request: Request, call_next):
    response = await call_next(request)
    for name, value in SECURITY_HEADERS.items():
        response.headers.setdefault(name, value)
    return response


class AnalysisJob(BaseModel):
    jobId: str
    applicationId: str | None = None
    documentId: str
    documentType: str
    versionId: str | None = None
    versionNo: int | None = None
    storageKey: str | None = None
    mime: str | None = None
    sha256: str | None = None
    contentUrl: str | None = None


class AnalysisAccepted(BaseModel):
    jobId: str
    status: str


def require_service_token(authorization: str | None = Header(default=None)) -> None:
    if not settings.service_token:
        raise HTTPException(status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                            detail="AI_SERVICE_TOKEN is not configured on the AI service.")
    expected = f"Bearer {settings.service_token}"
    if authorization is None or not hmac.compare_digest(authorization, expected):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED,
                            detail="A valid service token is required.")


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok"}


@app.post("/internal/v1/analysis-jobs", status_code=status.HTTP_202_ACCEPTED,
          dependencies=[Depends(require_service_token)])
def submit_job(job: AnalysisJob, background: BackgroundTasks) -> AnalysisAccepted:
    payload: dict[str, Any] = job.model_dump()
    mode = "queued"
    if settings.task_always_eager:
        background.add_task(run_job, payload)
        mode = "inline"
    else:
        try:
            process_document.delay(payload)
        except Exception as error:  # noqa: BLE001 - broker down: still process the job locally
            log.warning("could not queue job %s on the broker (%s); using a background task", job.jobId, error)
            background.add_task(run_job, payload)
            mode = "fallback"
    log.info("accepted job %s for document %s (%s) mode=%s", job.jobId, job.documentId, job.documentType, mode)
    return AnalysisAccepted(jobId=job.jobId, status="queued")
