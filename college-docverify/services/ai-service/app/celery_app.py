"""Celery application: background worker for analysis jobs (Redis broker, both free)."""

from celery import Celery

from .config import settings

celery = Celery("docverify-ai", broker=settings.broker_url or "memory://", include=["app.tasks"])
celery.conf.update(
    task_always_eager=settings.task_always_eager,
    task_serializer="json",
    accept_content=["json"],
    task_ignore_result=True,
    broker_connection_retry_on_startup=True,
)
