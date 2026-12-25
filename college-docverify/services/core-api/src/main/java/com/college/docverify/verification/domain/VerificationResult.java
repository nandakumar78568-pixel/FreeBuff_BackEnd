package com.college.docverify.verification.domain;

/**
 * What every verification provider returns: one status, an optional source reference (for
 * example a DigiLocker URI), a short detail, and how many external attempts it took.
 */
public record VerificationResult(VerificationStatus status, String sourceRef, String detail, int attempts) {

    public static VerificationResult of(VerificationStatus status, String sourceRef, String detail) {
        return new VerificationResult(status, sourceRef, detail, 1);
    }

    public static VerificationResult unavailable(String detail, int attempts) {
        return new VerificationResult(VerificationStatus.SOURCE_UNAVAILABLE, null, detail, attempts);
    }
}
