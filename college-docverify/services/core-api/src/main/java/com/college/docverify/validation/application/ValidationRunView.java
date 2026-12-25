package com.college.docverify.validation.application;

import com.college.docverify.validation.domain.RunStatus;
import com.college.docverify.validation.domain.ValidationRun;
import java.time.Instant;
import java.util.UUID;

public record ValidationRunView(UUID id, UUID applicationId, String ruleSetVersion, RunStatus status,
        Instant startedAt, Instant finishedAt, int rulesEvaluated, int failedRules, int findingCount,
        String errorMessage) {

    static ValidationRunView from(ValidationRun run) {
        return new ValidationRunView(run.getId(), run.getApplicationId(), run.getRuleSetVersion(), run.getStatus(),
                run.getStartedAt(), run.getFinishedAt(), run.getRulesEvaluated(), run.getFailedRules(),
                run.getFindingCount(), run.getErrorMessage());
    }
}
