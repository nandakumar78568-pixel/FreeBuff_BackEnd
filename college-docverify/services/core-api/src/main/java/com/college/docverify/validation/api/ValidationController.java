package com.college.docverify.validation.api;

import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.validation.application.ValidationQueries;
import com.college.docverify.validation.application.ValidationReportView;
import com.college.docverify.validation.application.ValidationRunView;
import com.college.docverify.validation.application.RunValidation;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ValidationController {

    private final RunValidation runValidation;
    private final ValidationQueries queries;

    public ValidationController(RunValidation runValidation, ValidationQueries queries) {
        this.runValidation = runValidation;
        this.queries = queries;
    }

    /** Run the active rules again for an application. Background work: 202 with a Location to the run. */
    @PostMapping("/applications/{applicationId}/validation-runs")
    @PreAuthorize("hasAnyRole('APPLICANT','VERIFIER','ADMISSION_OFFICER')")
    public ResponseEntity<ValidationRunView> run(@AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID applicationId) {
        ValidationRunView view = runValidation.execute(CurrentUser.from(jwt), applicationId);
        return ResponseEntity.accepted()
                .location(URI.create("/api/v1/validation-runs/" + view.id()))
                .body(view);
    }

    @GetMapping("/validation-runs/{id}")
    @PreAuthorize("hasAnyRole('APPLICANT','VERIFIER','ADMISSION_OFFICER')")
    public ValidationRunView runStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return queries.run(CurrentUser.from(jwt), id);
    }

    /** The latest structured validation report: every rule result and the summary counts. */
    @GetMapping("/applications/{applicationId}/validation-report")
    @PreAuthorize("hasAnyRole('APPLICANT','VERIFIER','ADMISSION_OFFICER')")
    public ValidationReportView report(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID applicationId) {
        return queries.report(CurrentUser.from(jwt), applicationId);
    }
}
