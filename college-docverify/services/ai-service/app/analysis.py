"""Analysis orchestrator: classification, OCR, field extraction, tamper, hash, QR, photo and signature checks.

Duplicate checks run in the Core API: it compares the sha256 (exact duplicate) and the perceptualHash
(look-alike) with documents of other applications. This service only reports the values.
"""

import logging
from typing import Any

from PIL import Image
from pypdf import PdfReader
import io

from .checks import decode_qr, pdf_metadata_hits, perceptual_hash, photo_check, signature_check, tamper_check
from .extraction import detect_type, extract_fields, read_pdf_pages
from .ocr import ocr_image, ocr_pdf, open_image, render_pdf_pages

log = logging.getLogger("ai-service")

IMAGE_TYPES = {"PHOTO", "SIGNATURE"}


def _marker(field: str, value: str, page: int | None = None) -> dict[str, Any]:
    return {"field": field, "value": value, "confidence": 1.0, "page": page, "box": None}


def _analyse_pdf(content: bytes, original_type: str) -> dict[str, Any]:
    pages = read_pdf_pages(content)
    images: list[Image.Image] = []
    if not any(page.strip() for page in pages):
        # No text layer: it is a scan. Render the pages and run OCR.
        images = render_pdf_pages(content)
        pages = [ocr_image(image) for image in images] if images else ocr_pdf(content)
    detected = detect_type(pages) or original_type
    fields: list[dict[str, Any]] = extract_fields(pages)

    # Tamper signs: editor keywords in PDF metadata.
    hits: list[str] = []
    try:
        reader = PdfReader(io.BytesIO(content))
        hits = pdf_metadata_hits(reader.metadata)
    except Exception:  # noqa: BLE001 - unreadable metadata is not fatal
        pass
    fields.append(_marker("tamperScore", "0.000"))
    fields.append(_marker("tamperSuspected", "true" if hits else "false"))
    fields.append(_marker("tamperDetail",
                          ("editor metadata: " + ", ".join(hits)) if hits else "no tamper signs in PDF metadata"))

    if images:
        first = images[0]
        fields.append(_marker("perceptualHash", perceptual_hash(first)))
        qr = decode_qr(first)
        if qr and not any(f["field"] == "qrCode" for f in fields):
            fields.append({"field": "qrCode", "value": qr, "confidence": 0.9, "page": 1, "box": None})
    return {"detectedType": detected, "documentStatus": None, "fields": fields}


def _analyse_image(image: Image.Image, original_type: str) -> dict[str, Any]:
    text = ocr_image(image)
    pages = [text]
    detected = original_type if original_type in IMAGE_TYPES else (detect_type(pages) or original_type)
    fields: list[dict[str, Any]] = extract_fields(pages)

    tamper = tamper_check(image)
    fields.append(_marker("tamperScore", tamper["score"]))
    fields.append(_marker("tamperSuspected", tamper["suspected"]))
    fields.append(_marker("tamperDetail", tamper["detail"]))
    fields.append(_marker("perceptualHash", perceptual_hash(image)))

    if not any(f["field"] == "qrCode" for f in fields):
        qr = decode_qr(image)
        if qr:
            fields.append({"field": "qrCode", "value": qr, "confidence": 0.9, "page": 1, "box": None})

    if original_type == "PHOTO":
        photo = photo_check(image)
        fields.append(_marker("photoCheck", photo["result"]))
        if photo["reason"]:
            fields.append(_marker("photoCheckReason", photo["reason"]))
        fields.append(_marker("faceCount", str(photo["faces"])))
        fields.append(_marker("imageWidth", str(photo["width"])))
        fields.append(_marker("imageHeight", str(photo["height"])))
        fields.append(_marker("blurScore", str(photo["blur"])))
    elif original_type == "SIGNATURE":
        signature = signature_check(image)
        fields.append(_marker("signatureCheck", signature["result"]))
        if signature["reason"]:
            fields.append(_marker("signatureCheckReason", signature["reason"]))
    return {"detectedType": detected, "documentStatus": None, "fields": fields}


def analyse_document(content: bytes, mime: str, original_type: str) -> dict[str, Any]:
    """Analyse a PDF or an image. Always returns at least one field (the Core API requires it)."""
    is_pdf = "pdf" in (mime or "").lower() or content[:4] == b"%PDF"
    if is_pdf:
        try:
            return _analyse_pdf(content, original_type)
        except Exception:  # noqa: BLE001 - a broken PDF still gets a marker-only answer
            log.exception("PDF analysis failed; returning basic markers")
            return {"detectedType": original_type, "documentStatus": None,
                    "fields": [_marker("textDetected", "false"),
                               _marker("tamperScore", "0.000"),
                               _marker("tamperSuspected", "false"),
                               _marker("tamperDetail", "PDF could not be read")]}
    image = open_image(content)
    if image is not None:
        try:
            return _analyse_image(image, original_type)
        except Exception:  # noqa: BLE001 - a broken image still gets a marker-only answer
            log.exception("image analysis failed; returning basic markers")
    return {"detectedType": original_type, "documentStatus": None,
            "fields": [_marker("textDetected", "false"),
                       _marker("tamperScore", "0.000"),
                       _marker("tamperSuspected", "false"),
                       _marker("tamperDetail", "file could not be read as a PDF or an image")]}
