package com.college.docverify.findings.domain;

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

/**
 * An advisory anomaly raised by the rule engine or the AI service. It never rejects anyone:
 * only a human reviewer confirms or dismisses it, and only a human decision rejects an application.
 */
@Entity
@Table(name = "findings")
public class Finding {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "application_id", nullable = false, updatable = false)
    private UUID applicationId;

    @Column(name = "run_id", updatable = false)
    private UUID runId;

    @Column(name = "document_id", updatable = false)
    private UUID documentId;

    @Column(nullable = false, updatable = false, length = 40)
    private String category;

    @Column(nullable = false, updatable = false, length = 16)
    private String severity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private FindingStatus status;

    @Column(nullable = false, updatable = false)
    private boolean advisory;

    @Column(nullable = false, updatable = false)
    private String reason;

    /** JSON array of evidence items: documentId, field, value, page, box, confidence. */
    @Column(nullable = false, updatable = false)
    private String evidence;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "review_comment")
    private String reviewComment;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Finding() {
    }

    public static Finding open(UUID applicationId, UUID runId, UUID documentId, String category, String severity,
            String reason, String evidenceJson, Instant now) {
        Finding finding = new Finding();
        finding.applicationId = applicationId;
        finding.runId = runId;
        finding.documentId = documentId;
        finding.category = category;
        finding.severity = severity;
        finding.status = FindingStatus.OPEN;
        finding.advisory = true;
        finding.reason = reason;
        finding.evidence = evidenceJson == null || evidenceJson.isBlank() ? "[]" : evidenceJson;
        finding.createdAt = now;
        return finding;
    }

    /** A reviewer confirms or dismisses an OPEN finding. A comment is always required. */
    public void dispose(FindingStatus disposition, UUID reviewer, String comment, Instant now) {
        if (disposition != FindingStatus.CONFIRMED && disposition != FindingStatus.DISMISSED) {
            throw DocVerifyException.badRequest("invalid-disposition", "Invalid disposition",
                    "A finding can only be CONFIRMED or DISMISSED.");
        }
        if (this.status != FindingStatus.OPEN) {
            throw DocVerifyException.conflict("finding-already-disposed", "Finding already reviewed",
                    "This finding is already " + this.status + ".");
        }
        this.status = disposition;
        this.reviewedBy = reviewer;
        this.reviewedAt = now;
        this.reviewComment = comment;
    }

    public UUID getId() {
        return id;
    }

    public UUID getApplicationId() {
        return applicationId;
    }

    public UUID getRunId() {
        return runId;
    }

    public UUID getDocumentId() {
        return documentId;
    }

    public String getCategory() {
        return category;
    }

    public String getSeverity() {
        return severity;
    }

    public FindingStatus getStatus() {
        return status;
    }

    public boolean isAdvisory() {
        return advisory;
    }

    public String getReason() {
        return reason;
    }

    public String getEvidence() {
        return evidence;
    }

    public UUID getReviewedBy() {
        return reviewedBy;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public String getReviewComment() {
        return reviewComment;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
