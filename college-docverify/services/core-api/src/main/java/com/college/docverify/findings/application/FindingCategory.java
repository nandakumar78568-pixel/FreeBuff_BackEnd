package com.college.docverify.findings.application;

/** What kind of problem a finding reports. */
public enum FindingCategory {
    MISSING_DOCUMENT,
    MISSING_FIELD,
    EXPIRED_DOCUMENT,
    DATA_MISMATCH,
    DOCUMENT_TYPE_MISMATCH,
    TAMPER_SUSPECTED,
    DUPLICATE_DOCUMENT,
    PHOTO_CHECK,
    OTHER
}
