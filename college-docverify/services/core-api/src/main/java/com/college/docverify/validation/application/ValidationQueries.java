package com.college.docverify.validation.application;

import com.college.docverify.admission.application.ApplicationQueries;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.validation.domain.ResultOutcome;
import com.college.docverify.validation.domain.ValidationResult;
import com.college.docverify.validation.domain.ValidationRun;
import com.college.docverify.validation.domain.ValidationRunRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads validation runs and builds the structured report. */
@Service
public class ValidationQueries {

    private final ValidationRunRepository runs;
    private final ApplicationQueries applications;

    public ValidationQueries(ValidationRunRepository runs, ApplicationQueries applications) {
        this.runs = runs;
        this.applications = applications;
    }

    @Transactional(readOnly = true)
    public ValidationRunView run(CurrentUser me, UUID runId) {
        ValidationRun run = runs.findRun(runId)
                .orElseThrow(() -> DocVerifyException.notFound("Validation run not found."));
        applications.get(me, run.getApplicationId());     // object-level check
        return ValidationRunView.from(run);
    }

    @Transactional(readOnly = true)
    public ValidationReportView report(CurrentUser me, UUID applicationId) {
        applications.get(me, applicationId);              // object-level check
        ValidationRun run = runs.findLatestRun(applicationId)
                .orElseThrow(() -> DocVerifyException.notFound("No validation run exists for this application."));
        List<ValidationResult> results = runs.findResults(run.getId());
        int passed = (int) results.stream().filter(r -> r.getOutcome() == ResultOutcome.PASS).count();
        int failed = (int) results.stream().filter(r -> r.getOutcome() == ResultOutcome.FAIL).count();
        int notApplicable = (int) results.stream().filter(r -> r.getOutcome() == ResultOutcome.NOT_APPLICABLE).count();
        ValidationReportView.Summary summary = new ValidationReportView.Summary(results.size(), passed, failed,
                notApplicable, run.getFindingCount());
        return new ValidationReportView(run.getApplicationId(), run.getId(), run.getRuleSetVersion(),
                run.getStatus(), run.getStartedAt(), run.getFinishedAt(), summary,
                results.stream().map(ValidationResultView::from).toList());
    }
}
