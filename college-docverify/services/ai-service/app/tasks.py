"""Celery tasks. Start a worker with: celery -A app.celery_app:celery worker --loglevel=INFO"""

from typing import Any

from .celery_app import celery
from .pipeline import run_job


@celery.task(name="analysis.process_document")
def process_document(job: dict[str, Any]) -> None:
    run_job(job)
