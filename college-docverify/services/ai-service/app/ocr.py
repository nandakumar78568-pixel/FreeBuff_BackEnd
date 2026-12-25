"""Text from images and scanned PDFs with Tesseract OCR (free, Apache-2.0)."""

import io
import logging
from typing import Any

import pytesseract
from PIL import Image

log = logging.getLogger("ai-service")

MAX_OCR_PAGES = 5


def ocr_image(image: Image.Image) -> str:
    try:
        return pytesseract.image_to_string(image) or ""
    except Exception as error:  # noqa: BLE001 - keep the job alive when OCR is not available
        log.warning("OCR failed: %s", error)
        return ""


def open_image(content: bytes) -> Image.Image | None:
    try:
        image = Image.open(io.BytesIO(content))
        image.load()
        return image.convert("RGB")
    except Exception as error:  # noqa: BLE001 - not a readable image
        log.warning("could not open image: %s", error)
        return None


def render_pdf_pages(content: bytes, max_pages: int = MAX_OCR_PAGES) -> list[Image.Image]:
    """Rasterise the first pages of a PDF (used when there is no text layer, for example a scan)."""
    try:
        import pypdfium2 as pdfium

        document = pdfium.PdfDocument(content)
        images: list[Image.Image] = []
        for index in range(min(len(document), max_pages)):
            bitmap = document[index].render(scale=2.0)
            images.append(bitmap.to_pil().convert("RGB"))
        return images
    except Exception as error:  # noqa: BLE001 - a broken PDF must not crash the service
        log.warning("could not render PDF pages: %s", error)
        return []


def ocr_pdf(content: bytes) -> list[str]:
    """OCR text of each rendered page of a scanned PDF."""
    return [ocr_image(image) for image in render_pdf_pages(content)]


def image_info(image: Image.Image) -> dict[str, Any]:
    return {"width": image.width, "height": image.height}
