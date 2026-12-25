"""Free image checks with Pillow and OpenCV: tamper signs, perceptual hash, QR, photo and signature."""

import io
import re
from typing import Any

import cv2
import numpy as np
from PIL import Image, ExifTags

QR_RE = re.compile(r"\b(DVQR\.[A-Za-z0-9_\-]+\.[A-Za-z0-9_\-]+)")

# Keywords of common photo and image editors found in file metadata.
EDITOR_KEYWORDS = (
    "photoshop", "gimp", "canva", "pixlr", "affinity", "illustrator", "paint.net",
    "lightroom", "snapseed", "inkscape", "krita", "pixelmator", "figma", "coreldraw",
)

# Below this size (in pixels) a photo or signature image is too small to check.
MIN_PHOTO_SIDE = 150
MIN_SIGNATURE_WIDTH = 50
MIN_SIGNATURE_HEIGHT = 20


def perceptual_hash(image: Image.Image) -> str:
    """dHash: 64 bits as 16 hex characters. Two images with a small hamming distance look alike."""
    small = image.convert("L").resize((9, 8), Image.LANCZOS)
    pixels = list(small.getdata())
    bits = 0
    for row in range(8):
        for col in range(8):
            left = pixels[row * 9 + col]
            right = pixels[row * 9 + col + 1]
            bits = (bits << 1) | (1 if left > right else 0)
    return f"{bits:016x}"


def _editor_hits(values: list[str]) -> list[str]:
    hits: list[str] = []
    for value in values:
        if not value:
            continue
        lower = value.lower()
        for keyword in EDITOR_KEYWORDS:
            if keyword in lower:
                hits.append(f"{keyword} ({value.strip()[:80]})")
                break
    return hits


def metadata_hits(image: Image.Image) -> list[str]:
    values: list[str] = []
    for key, value in (image.info or {}).items():
        if isinstance(value, (str, bytes)):
            values.append(value.decode("utf-8", "ignore") if isinstance(value, bytes) else value)
        else:
            values.append(str(key))
        if isinstance(key, str):
            values.append(key)
    try:
        exif = image.getexif()
        for tag, value in exif.items():
            name = ExifTags.TAGS.get(tag, str(tag))
            if name in ("Software", "Artist", "ImageDescription", "Make", "Model"):
                values.append(str(value))
    except Exception:  # noqa: BLE001 - bad EXIF is not an error
        pass
    return _editor_hits(values)


def ela_score(image: Image.Image) -> float:
    """Error level analysis: re-save as JPEG and measure the mean pixel difference (0.0 to 1.0)."""
    try:
        rgb = image.convert("RGB")
        buffer = io.BytesIO()
        rgb.save(buffer, format="JPEG", quality=90)
        buffer.seek(0)
        recompressed = Image.open(buffer).convert("RGB")
        original = np.asarray(rgb, dtype=np.int16)
        saved = np.asarray(recompressed, dtype=np.int16)
        mean_diff = float(np.mean(np.abs(original - saved)))
        return round(min(1.0, mean_diff / 50.0), 3)
    except Exception:  # noqa: BLE001
        return 0.0


def tamper_check(image: Image.Image) -> dict[str, Any]:
    hits = metadata_hits(image)
    score = ela_score(image)
    suspected = bool(hits) or score >= 0.25
    parts: list[str] = []
    if hits:
        parts.append("editor metadata: " + ", ".join(hits))
    if score >= 0.25:
        parts.append(f"high error-level score {score:.3f}")
    detail = "; ".join(parts) if parts else f"no tamper signs (score {score:.3f})"
    return {"score": f"{score:.3f}", "suspected": "true" if suspected else "false", "detail": detail}


def pdf_metadata_hits(metadata: Any) -> list[str]:
    """Editor keywords in PDF metadata (Producer, Creator, Author, Title)."""
    if not metadata:
        return []
    values: list[str] = []
    try:
        for key, value in metadata.items():
            values.append(f"{key}={value}")
    except Exception:  # noqa: BLE001
        return []
    return _editor_hits(values)


def decode_qr(image: Image.Image) -> str | None:
    """Decode a QR code. Returns a DVQR value when one is found."""
    try:
        array = cv2.cvtColor(np.asarray(image.convert("RGB")), cv2.COLOR_RGB2BGR)
        data, _, _ = cv2.QRCodeDetector().detectAndDecode(array)
        if data:
            match = QR_RE.search(data)
            if match:
                return match.group(1)
            return data.strip()[:200] or None
    except Exception:  # noqa: BLE001 - QR decode is advisory
        pass
    return None


def blur_score(image: Image.Image) -> float:
    try:
        gray = cv2.cvtColor(np.asarray(image.convert("RGB")), cv2.COLOR_RGB2GRAY)
        return round(float(cv2.Laplacian(gray, cv2.CV_64F).var()), 2)
    except Exception:  # noqa: BLE001
        return 0.0


def photo_check(image: Image.Image) -> dict[str, Any]:
    """Face check with the free OpenCV Haar cascade: exactly one face and a usable size pass."""
    width, height = image.size
    blur = blur_score(image)
    faces = 0
    try:
        gray = cv2.cvtColor(np.asarray(image.convert("RGB")), cv2.COLOR_RGB2GRAY)
        cascade_path = cv2.data.haarcascades + "haarcascade_frontalface_default.xml"
        cascade = cv2.CascadeClassifier(cascade_path)
        detected = cascade.detectMultiScale(gray, scaleFactor=1.1, minNeighbors=5, minSize=(30, 30))
        faces = 0 if detected is None else len(detected)
    except Exception:  # noqa: BLE001
        faces = -1
    reason = ""
    passed = True
    if min(width, height) < MIN_PHOTO_SIDE:
        passed = False
        reason = f"image is too small ({width}x{height}, minimum side {MIN_PHOTO_SIDE})"
    elif faces == 0:
        passed = False
        reason = "no face found in the photo"
    elif faces > 1:
        passed = False
        reason = f"{faces} faces found; the photo must show exactly one person"
    elif faces < 0:
        passed = False
        reason = "face check could not run"
    return {
        "result": "PASS" if passed else "FAIL",
        "reason": reason,
        "faces": faces,
        "width": width,
        "height": height,
        "blur": blur,
    }


def signature_check(image: Image.Image) -> dict[str, Any]:
    """Signature check: dark ink on a light background, not blank, not a full black page."""
    width, height = image.size
    passed = True
    reason = ""
    if width < MIN_SIGNATURE_WIDTH or height < MIN_SIGNATURE_HEIGHT:
        passed = False
        reason = f"image is too small ({width}x{height})"
    else:
        gray = cv2.cvtColor(np.asarray(image.convert("RGB")), cv2.COLOR_RGB2GRAY)
        dark = int(np.sum(gray < 128))
        ratio = dark / float(width * height)
        if ratio < 0.002:
            passed = False
            reason = "no signature ink found (image looks blank)"
        elif ratio > 0.6:
            passed = False
            reason = "image is mostly dark; it does not look like a signature"
    return {"result": "PASS" if passed else "FAIL", "reason": reason}
