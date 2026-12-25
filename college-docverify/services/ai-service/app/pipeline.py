"""One analysis job: fetch the file from the Core API, analyse it and post the result back."""

import logging
import mimetypes
from typing import Any

from .analysis import analyse_document
from .config import settings
from .core_client import CoreApiError, fetch_document, post_result

log = logging.getLogger("ai-service")


def run_job(job: dict[str, Any]) -> None:
    """Fetch the file, analyse it and post the result. Never raise into the caller."""
    job_id = job.get("jobId")
    document_id = job.get("documentId")
    try:
        content_url = job.get("contentUrl") or (
            f"{settings.core_base_url}/internal/v1/documents/{document_id}/content"
            + (f"?version={job['versionNo']}" if job.get("versionNo") is not None else "")
        )
        content = fetch_document(content_url, job.get("sha256"))
        mime = (job.get("mime") or "").lower() or mimetypes.guess_type(content_url)[0] or ""
        result = analyse_document(content, mime, job.get("documentType") or "OTHER")
        payload: dict[str, Any] = {
            "jobId": job_id,
            "applicationId": job.get("applicationId"),
            "documentId": document_id,
            **result,
        }
        answer = post_result(payload)
        log.info("job %s done for document %s: fields=%s validationRun=%s", job_id, document_id,
                 len(result["fields"]), answer.get("validationRunId"))
    except CoreApiError as error:
        log.error("job %s failed to fetch or post document %s: %s", job_id, document_id, error)
    except Exception:  # noqa: BLE001 - a bad file must not crash the worker
        log.exception("job %s failed for document %s", job_id, document_id)
