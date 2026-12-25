package com.college.docverify.review.domain;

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

/** One human decision on one application. A decision is never edited or deleted. */
@Entity
@Table(name = "decisions")
public class Decision {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "application_id", nullable = false, updatable = false)
    private UUID applicationId;

    @Column(name = "reviewer_id", nullable = false, updatable = false)
    private UUID reviewerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 32)
    private DecisionOutcome outcome;

    @Column(nullable = false, updatable = false)
    private String reason;

    @Column(name = "correction_deadline", updatable = false)
    private Instant correctionDeadline;

    @Column(name = "decided_at", nullable = false, updatable = false)
    private Instant decidedAt;

    protected Decision() {
    }

    public static Decision of(UUID applicationId, UUID reviewerId, DecisionOutcome outcome, String reason,
            Instant correctionDeadline, Instant now) {
        Decision decision = new Decision();
        decision.applicationId = applicationId;
        decision.reviewerId = reviewerId;
        decision.outcome = outcome;
        decision.reason = reason;
        decision.correctionDeadline = correctionDeadline;
        decision.decidedAt = now;
        return decision;
    }

    public UUID getId() {
        return id;
    }

    public UUID getApplicationId() {
        return applicationId;
    }

    public UUID getReviewerId() {
        return reviewerId;
    }

    public DecisionOutcome getOutcome() {
        return outcome;
    }

    public String getReason() {
        return reason;
    }

    public Instant getCorrectionDeadline() {
        return correctionDeadline;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }
}
