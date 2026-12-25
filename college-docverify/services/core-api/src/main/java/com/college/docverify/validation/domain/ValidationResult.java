package com.college.docverify.validation.domain;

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

/** The outcome of one rule in one validation run. */
@Entity
@Table(name = "validation_results")
public class ValidationResult {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "run_id", nullable = false, updatable = false)
    private UUID runId;

    @Column(name = "rule_code", nullable = false, updatable = false, length = 64)
    private String ruleCode;

    @Column(name = "rule_version", nullable = false, updatable = false)
    private int ruleVersion;

    @Column(name = "rule_name", nullable = false, updatable = false, length = 200)
    private String ruleName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private ResultOutcome outcome;

    @Column(nullable = false, updatable = false)
    private String message;

    @Column(name = "document_id", updatable = false)
    private UUID documentId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ValidationResult() {
    }

    public static ValidationResult of(UUID runId, Rule rule, ResultOutcome outcome, String message, UUID documentId,
            Instant now) {
        ValidationResult result = new ValidationResult();
        result.runId = runId;
        result.ruleCode = rule.code();
        result.ruleVersion = rule.version();
        result.ruleName = rule.name();
        result.outcome = outcome;
        result.message = message;
        result.documentId = documentId;
        result.createdAt = now;
        return result;
    }

    public UUID getId() {
        return id;
    }

    public UUID getRunId() {
        return runId;
    }

    public String getRuleCode() {
        return ruleCode;
    }

    public int getRuleVersion() {
        return ruleVersion;
    }

    public String getRuleName() {
        return ruleName;
    }

    public ResultOutcome getOutcome() {
        return outcome;
    }

    public String getMessage() {
        return message;
    }

    public UUID getDocumentId() {
        return documentId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
