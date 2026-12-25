"""HTTP calls to the Core API with the service token."""

import logging
import threading
import time
from typing import Any

import httpx

from .config import settings

log = logging.getLogger("ai-service")

# Result posts run one at a time: parallel posts for the same application hit the same row
# (status moves to UNDER_REVIEW) and would clash on its version number.
_post_lock = threading.Lock()


class CoreApiError(RuntimeError):
    pass


def _headers() -> dict[str, str]:
    return {"Authorization": f"Bearer {settings.service_token}"}


def fetch_document(content_url: str, sha256: str | None) -> bytes:
    """Download the document bytes. Retries once on a short or failed transfer."""
    last_error: Exception | None = None
    for attempt in (1, 2):
        try:
            with httpx.Client(timeout=settings.http_timeout_seconds, follow_redirects=True) as client:
                response = client.get(content_url, headers=_headers())
                response.raise_for_status()
            if sha256 and len(sha256) == 64:
                from hashlib import sha256 as digest

                actual = digest(response.content).hexdigest()
                if actual != sha256.lower():
                    raise CoreApiError("sha256 mismatch: file changed on the server")
            return response.content
        except Exception as error:  # noqa: BLE001 - retry any transport or status error once
            last_error = error
            log.warning("fetch attempt %s failed for %s: %s", attempt, content_url, error)
    raise CoreApiError(str(last_error))


def post_result(payload: dict[str, Any]) -> dict[str, Any]:
    url = f"{settings.core_base_url}/internal/v1/analysis-results"
    with _post_lock:
        for attempt in range(1, 5):
            with httpx.Client(timeout=settings.http_timeout_seconds) as client:
                response = client.post(url, json=payload, headers=_headers())
            if response.status_code in (409, 412) and attempt < 4:
                log.warning("result post for document %s got HTTP %s, retry %s",
                            payload.get("documentId"), response.status_code, attempt)
                time.sleep(0.25 * attempt)
                continue
            response.raise_for_status()
            if response.headers.get("content-type", "").startswith("application/json"):
                return response.json()
            return {}
    return {}
