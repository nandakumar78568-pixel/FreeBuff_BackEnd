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

/** One evaluation of the active rules for one application. Every result records which rule version produced it. */
@Entity
@Table(name = "validation_runs")
public class ValidationRun {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "application_id", nullable = false, updatable = false)
    private UUID applicationId;

    @Column(name = "rule_set_version", nullable = false, updatable = false, length = 120)
    private String ruleSetVersion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private RunStatus status;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(name = "rules_evaluated", nullable = false)
    private int rulesEvaluated;

    @Column(name = "failed_rules", nullable = false)
    private int failedRules;

    @Column(name = "finding_count", nullable = false)
    private int findingCount;

    @Column(name = "error_message")
    private String errorMessage;

    protected ValidationRun() {
    }

    public static ValidationRun start(UUID applicationId, String ruleSetVersion, Instant now) {
        ValidationRun run = new ValidationRun();
        run.applicationId = applicationId;
        run.ruleSetVersion = ruleSetVersion;
        run.status = RunStatus.RUNNING;
        run.startedAt = now;
        return run;
    }

    public void complete(int rulesEvaluated, int failedRules, int findingCount, Instant now) {
        this.status = RunStatus.COMPLETED;
        this.rulesEvaluated = rulesEvaluated;
        this.failedRules = failedRules;
        this.findingCount = findingCount;
        this.finishedAt = now;
    }

    public void fail(String message, int rulesEvaluated, Instant now) {
        this.status = RunStatus.FAILED;
        this.errorMessage = message;
        this.rulesEvaluated = rulesEvaluated;
        this.finishedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getApplicationId() {
        return applicationId;
    }

    public String getRuleSetVersion() {
        return ruleSetVersion;
    }

    public RunStatus getStatus() {
        return status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public int getRulesEvaluated() {
        return rulesEvaluated;
    }

    public int getFailedRules() {
        return failedRules;
    }

    public int getFindingCount() {
        return findingCount;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
