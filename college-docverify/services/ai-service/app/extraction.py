"""Simple text extraction for the first AI slice.

It reads the text layer of a PDF and looks for a few labelled fields with patterns.
This is a placeholder for a real OCR/NLP model; the contract with the Core API stays the same.
"""

import io
import re
from datetime import datetime
from typing import Any

from pypdf import PdfReader

DATE_FORMATS = ("%d/%m/%Y", "%d-%m-%Y", "%Y-%m-%d", "%d.%m.%Y", "%d/%m/%y", "%d-%m-%y", "%d %B %Y", "%d %b %Y")

# Each name word starts with a capital and has no lower-to-upper jump ("KDate" is not a word).
NAME_RE = re.compile(
    r"(?i:(?:student|candidate|applicant)?\s*name)\s*[:\-]\s*([A-Z][a-z]*\.?(?:\s+[A-Z][a-z]*\.?){0,4})"
)
DOB_RE = re.compile(
    r"(?:date\s+of\s+birth|d\.?o\.?b\.?)\s*[:\-]\s*([0-9]{1,4}[\/\-\. ][0-9A-Za-z]{1,12}[\/\-\. ][0-9]{2,4})",
    re.IGNORECASE,
)
VALID_UNTIL_RE = re.compile(
    r"valid\s+(?:until|till|upto|up\s+to)\s*[:\-]\s*([0-9]{1,4}[\/\-\. ][0-9A-Za-z]{1,12}[\/\-\. ][0-9]{2,4})",
    re.IGNORECASE,
)

# PDF text can run two labels together ("Asha Kumari Date of Birth"); cut the name at the next label.
NAME_STOP_RE = re.compile(
    r"\s+(?:Date|Dob|D\.O\.B\.?|Valid|Board|Father|Mother|Roll|Reg(?:istration)?|Address|Signature)\b"
)

QR_RE = re.compile(r"\bQR\s*(?:code)?\s*[:\-]\s*(DVQR\.[A-Za-z0-9_\-]+\.[A-Za-z0-9_\-]+)", re.IGNORECASE)

TYPE_KEYWORDS = (
    ("TENTH_MARKSHEET", ("tenth", "10th", "class x", "sslc")),
    ("TWELFTH_MARKSHEET", ("twelfth", "12th", "class xii", "higher secondary", "marksheet", "marks sheet", "statement of marks")),
    ("TRANSFER_CERTIFICATE", ("transfer certificate",)),
    ("INCOME_CERTIFICATE", ("income certificate", "annual income")),
    ("COMMUNITY_CERTIFICATE", ("community certificate", "caste certificate")),
    ("ENTRANCE_SCORE_CARD", ("entrance", "score card", "rank card")),
    ("DEGREE_CERTIFICATE", ("degree certificate", "bachelor")),
    ("DIPLOMA_CERTIFICATE", ("diploma certificate",)),
    ("ID_PROOF", ("aadhaar", "aadhar", "passport", "pan card", "identity card", "id proof", "voter")),
)


def read_pdf_pages(content: bytes) -> list[str]:
    """Text of each page. An empty list means the file has no text layer (for example a scan)."""
    reader = PdfReader(io.BytesIO(content))
    pages: list[str] = []
    for page in reader.pages:
        try:
            pages.append(page.extract_text() or "")
        except Exception:
            pages.append("")
    return pages


def to_iso_date(raw: str) -> str:
    text = " ".join(raw.strip().split())
    for fmt in DATE_FORMATS:
        try:
            return datetime.strptime(text, fmt).date().isoformat()
        except ValueError:
            continue
    return text


def _first_match(pages: list[str], pattern: re.Pattern[str]) -> tuple[str, int] | None:
    for index, text in enumerate(pages):
        match = pattern.search(text)
        if match:
            return " ".join(match.group(1).strip(" .:-").split()), index + 1
    return None


def _find_date_field(pages: list[str], pattern: re.Pattern[str]) -> dict[str, Any] | None:
    found = _first_match(pages, pattern)
    if not found:
        return None
    value, page = found
    return {"value": to_iso_date(value), "page": page, "confidence": 0.85}


def detect_type(pages: list[str]) -> str | None:
    text = " ".join(pages).lower()
    for doc_type, keywords in TYPE_KEYWORDS:
        if any(keyword in text for keyword in keywords):
            return doc_type
    return None


def extract_fields(pages: list[str]) -> list[dict[str, Any]]:
    """Fields in the shape the Core API expects: field, value, confidence, page, box."""
    fields: list[dict[str, Any]] = []

    name = _first_match(pages, NAME_RE)
    if name:
        value = NAME_STOP_RE.split(name[0])[0].strip()
        fields.append({"field": "studentName", "value": value, "confidence": 0.8, "page": name[1], "box": None})

    dob = _find_date_field(pages, DOB_RE)
    if dob:
        fields.append({"field": "dateOfBirth", "value": dob["value"], "confidence": dob["confidence"],
                       "page": dob["page"], "box": None})

    valid = _find_date_field(pages, VALID_UNTIL_RE)
    if valid:
        fields.append({"field": "validUntil", "value": valid["value"], "confidence": valid["confidence"],
                       "page": valid["page"], "box": None})

    for index, text in enumerate(pages):
        qr = QR_RE.search(text)
        if qr:
            fields.append({"field": "qrCode", "value": qr.group(1), "confidence": 0.95, "page": index + 1,
                           "box": None})
            break

    if not fields:
        # The Core API needs at least one field. Tell it if there was any readable text at all.
        has_text = any(page.strip() for page in pages)
        fields.append({"field": "textDetected", "value": "true" if has_text else "false", "confidence": 1.0,
                       "page": 1, "box": None})
    return fields


def analyse(content: bytes, original_type: str) -> dict[str, Any]:
    pages = read_pdf_pages(content)
    detected = detect_type(pages) or original_type
    return {
        "detectedType": detected,
        "documentStatus": None,
        "fields": extract_fields(pages),
    }
