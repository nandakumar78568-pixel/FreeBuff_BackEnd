import os


class Settings:
    """Configuration from environment variables (twelve-factor, same as the Core API)."""

    def __init__(self) -> None:
        self.service_token: str = os.getenv("AI_SERVICE_TOKEN", "")
        self.core_base_url: str = os.getenv("CORE_API_URL", "http://localhost:8080").rstrip("/")
        self.http_timeout_seconds: float = float(os.getenv("AI_HTTP_TIMEOUT_SECONDS", "10"))
        self.max_text_chars: int = int(os.getenv("AI_MAX_TEXT_CHARS", "20000"))
        # Celery broker (Redis, free). Empty string: run jobs in the API process (no broker).
        self.broker_url: str = os.getenv("AI_BROKER_URL", "redis://localhost:6379/0")
        self.task_always_eager: bool = os.getenv("AI_TASK_ALWAYS_EAGER", "").lower() in ("1", "true", "yes") \
            or not self.broker_url


settings = Settings()
