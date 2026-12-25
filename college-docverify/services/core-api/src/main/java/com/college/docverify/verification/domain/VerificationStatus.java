package com.college.docverify.verification.domain;

/** The result states of one verification request. The final five match the document statuses. */
public enum VerificationStatus {
    PENDING,
    VERIFIED,
    MISMATCH_DETECTED,
    EXPIRED,
    SOURCE_UNAVAILABLE,
    MANUAL_REVIEW_REQUIRED
}
