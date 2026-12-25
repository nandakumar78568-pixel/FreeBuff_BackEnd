# 0006 - AI checks with free models and Celery workers

Status: accepted (2026-12-25)

## Context

The first AI slice only read the text layer of a PDF. Scanned PDFs, images, tamper signs,
duplicates and photo quality were not checked. No paid model or paid API may be used.

## Decision

All checks use free, open-source components:

* **OCR**: Tesseract (`tesseract-ocr`, Apache-2.0) through `pytesseract`. Images and scanned PDFs
  (no text layer) are rendered with `pypdfium2` (Apache-2.0 / BSD) and read with OCR.
* **Classification and field extraction**: the same keyword and pattern rules as before
  (`extraction.py`) now run on OCR text too.
* **Tamper check**: Pillow (MIT-CMU) + OpenCV (Apache-2.0). Looks for editor keywords in image
  metadata and EXIF (`photoshop`, `gimp`, `canva`, ...) and computes an error-level analysis score
  (re-save as JPEG and measure the mean pixel difference). For PDFs, editor keywords in the PDF
  metadata are checked. Markers: `tamperScore` (0.000-1.000), `tamperSuspected` (true/false),
  `tamperDetail`. Suspected when metadata hits or score >= 0.25.
* **Perceptual hash**: 64-bit dHash (16 hex characters) computed with Pillow only. No extra
  library and no scipy.
* **QR check**: OpenCV `QRCodeDetector` reads `DVQR.<payload>.<signature>` codes from images.
* **Photo check** (type `PHOTO`): OpenCV Haar cascade face detection. Pass when there is exactly
  one face and the short side is at least 150 px. OpenCV is pinned to 4.x (`opencv-python-headless==4.14.0.94`)
  because OpenCV 5 removed `CascadeClassifier` and the bundled cascade files; with 5.x the face
  check could not run. Markers: `photoCheck` (PASS/FAIL),
  `photoCheckReason`, `faceCount`, `imageWidth`, `imageHeight`, `blurScore` (variance of Laplacian).
* **Signature check** (type `SIGNATURE`): dark pixel ratio between 0.002 and 0.6 and minimum size
  50x20 px. Markers: `signatureCheck`, `signatureCheckReason`.
* **Duplicate check** runs in the Core API (`RecordAnalysisResult`), because only it can see other
  applications: exact duplicate by `sha256` of stored file versions (`DUPLICATE_DOCUMENT`, HIGH)
  and look-alike by the `perceptualHash` field value in other applications (`DUPLICATE_DOCUMENT`,
  MEDIUM). Tamper signs raise `TAMPER_SUSPECTED` (HIGH); a failed photo check raises `PHOTO_CHECK`
  (MEDIUM). All are advisory findings for a human reviewer.
* **Background work**: Celery 5.7 with Redis 7 (both free, BSD). `POST /internal/v1/analysis-jobs`
  puts the job on the queue (`analysis.process_document`); the worker runs the pipeline. If the
  broker is down, the API falls back to a FastAPI background task. `AI_BROKER_URL` sets the broker;
  an empty value or `AI_TASK_ALWAYS_EAGER=true` runs jobs in the API process.
* `infra/docker-compose.yml` adds `redis`, `ai-worker` (`celery -A app.celery_app:celery worker`)
  and the S3 server.

## Consequences

* Facial recognition, liveness detection, deepfake detection and trained OCR models are not
  included. The checks are advisory and a human decides.
* Tesseract and OpenCV add about 100 MB to the AI image. The image needs rebuilds for security
  fixes from the base image (see `docs/security-scans.md`).
* The tamper and duplicate checks only flag signs; false positives are possible (for example a
  photo edited in Canva). A reviewer confirms or dismisses each finding.
