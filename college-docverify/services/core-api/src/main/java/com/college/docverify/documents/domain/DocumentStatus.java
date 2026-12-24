package com.college.docverify.documents.domain;

/** The verification status of one document (section 4 of the architecture document). */
public enum DocumentStatus {
    VERIFIED,
    MISMATCH_DETECTED,
    EXPIRED,
    VERIFICATION_PENDING,
    SOURCE_UNAVAILABLE,
    MANUAL_REVIEW_REQUIRED
}