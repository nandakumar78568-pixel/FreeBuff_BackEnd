package com.college.docverify.verification.domain;

import com.college.docverify.common.error.DocVerifyException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** One ask to an issuing source about one document. Requests are history; nothing is deleted. */
@Entity
@Table(name = "verification_requests")
public class VerificationRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "application_id", nullable = false, updatable = false)
    private UUID applicationId;

    @Column(name = "document_id", nullable = false, updatable = false)
    private UUID documentId;

    @Column(nullable = false, updatable = false, length = 32)
    private String provider;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private VerificationStatus status;

    @Column(name = "source_ref", length = 200)
    private String sourceRef;

    private String detail;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "requested_by", updatable = false)
    private UUID requestedBy;

    @Column(name = "requested_at", nullable = false, updatable = false)
    private Instant requestedAt;

    @Column(name = "responded_at")
    private Instant respondedAt;

    @Column(name = "resolved_by")
    private UUID resolvedBy;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    protected VerificationRequest() {
    }

    public static VerificationRequest start(UUID applicationId, UUID documentId, String provider, UUID requestedBy,
            Instant now) {
        VerificationRequest request = new VerificationRequest();
        request.applicationId = applicationId;
        request.documentId = documentId;
        request.provider = provider;
        request.status = VerificationStatus.PENDING;
        request.attempts = 0;
        request.requestedBy = requestedBy;
        request.requestedAt = now;
        return request;
    }

    /** Stores the provider answer. A request that is no longer PENDING is left alone. */
    public void complete(VerificationResult result, Instant now) {
        if (status != VerificationStatus.PENDING) {
            return;
        }
        if (result.status() == null || result.status() == VerificationStatus.PENDING) {
            throw new IllegalArgumentException("A provider must return a final verification status");
        }
        this.status = result.status();
        this.sourceRef = result.sourceRef();
        this.detail = result.detail();
        this.attempts += Math.max(result.attempts(), 0);
        this.respondedAt = now;
    }

    /** A verifier closes a manual review request with a final status and a note. */
    public void resolveManually(UUID actor, VerificationStatus outcome, String note, Instant now) {
        if (status != VerificationStatus.MANUAL_REVIEW_REQUIRED) {
            throw DocVerifyException.conflict("not-manual-review", "Request is not in the manual queue",
                    "Only a request in MANUAL_REVIEW_REQUIRED can be resolved by hand.");
        }
        if (outcome != VerificationStatus.VERIFIED && outcome != VerificationStatus.MISMATCH_DETECTED
                && outcome != VerificationStatus.EXPIRED) {
            throw DocVerifyException.badRequest("invalid-manual-outcome", "Invalid outcome",
                    "Use VERIFIED, MISMATCH_DETECTED or EXPIRED.");
        }
        this.status = outcome;
        this.detail = (detail == null || detail.isBlank() ? "" : detail + " | ") + "manual check: " + note;
        this.resolvedBy = actor;
        this.resolvedAt = now;
        if (this.respondedAt == null) {
            this.respondedAt = now;
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getApplicationId() {
        return applicationId;
    }

    public UUID getDocumentId() {
        return documentId;
    }

    public String getProvider() {
        return provider;
    }

    public VerificationStatus getStatus() {
        return status;
    }

    public String getSourceRef() {
        return sourceRef;
    }

    public String getDetail() {
        return detail;
    }

    public int getAttempts() {
        return attempts;
    }

    public UUID getRequestedBy() {
        return requestedBy;
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }

    public Instant getRespondedAt() {
        return respondedAt;
    }

    public UUID getResolvedBy() {
        return resolvedBy;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }
}
