package com.college.docverify.validation.application;

import com.college.docverify.validation.domain.RunStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** GET /applications/{id}/validation-report: the latest structured validation report. */
public record ValidationReportView(UUID applicationId, UUID runId, String ruleSetVersion, RunStatus status,
        Instant startedAt, Instant finishedAt, Summary summary, List<ValidationResultView> rules) {

    public record Summary(int rulesEvaluated, int passed, int failed, int notApplicable, int findings) {
    }
}
