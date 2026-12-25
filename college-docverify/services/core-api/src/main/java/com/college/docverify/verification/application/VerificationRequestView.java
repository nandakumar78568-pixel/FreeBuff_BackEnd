package com.college.docverify.verification.application;

import com.college.docverify.verification.domain.VerificationRequest;
import com.college.docverify.verification.domain.VerificationStatus;
import java.time.Instant;
import java.util.UUID;

/** One verification request as returned by the API: source, time and result. */
public record VerificationRequestView(UUID id, UUID applicationId, UUID documentId, String provider,
        VerificationStatus status, String sourceRef, String detail, int attempts, UUID requestedBy,
        Instant requestedAt, Instant respondedAt, UUID resolvedBy, Instant resolvedAt) {

    static VerificationRequestView from(VerificationRequest r) {
        return new VerificationRequestView(r.getId(), r.getApplicationId(), r.getDocumentId(), r.getProvider(),
                r.getStatus(), r.getSourceRef(), r.getDetail(), r.getAttempts(), r.getRequestedBy(),
                r.getRequestedAt(), r.getRespondedAt(), r.getResolvedBy(), r.getResolvedAt());
    }
}
