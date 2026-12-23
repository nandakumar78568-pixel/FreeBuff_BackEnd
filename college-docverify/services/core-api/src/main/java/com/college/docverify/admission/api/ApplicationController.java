package com.college.docverify.admission.api;

import com.college.docverify.admission.application.ApplicationQueries;
import com.college.docverify.admission.application.ApplicationView;
import com.college.docverify.admission.application.FormChanges;
import com.college.docverify.admission.application.StartApplication;
import com.college.docverify.admission.application.SubmitApplication;
import com.college.docverify.admission.application.UpdateApplicationForm;
import com.college.docverify.admission.domain.ApplicationStatus;
import com.college.docverify.common.paging.PageParams;
import com.college.docverify.common.paging.PageResult;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.web.ETags;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** HTTP only: translate requests to use-case calls and results to responses. No business logic here. */
@RestController
@RequestMapping("/api/v1/applications")
public class ApplicationController {

    private final StartApplication startApplication;
    private final UpdateApplicationForm updateApplicationForm;
    private final SubmitApplication submitApplication;
    private final ApplicationQueries queries;

    public ApplicationController(StartApplication startApplication, UpdateApplicationForm updateApplicationForm,
            SubmitApplication submitApplication, ApplicationQueries queries) {
        this.startApplication = startApplication;
        this.updateApplicationForm = updateApplicationForm;
        this.submitApplication = submitApplication;
        this.queries = queries;
    }

    @PostMapping
    @PreAuthorize("hasRole('APPLICANT')")
    public ResponseEntity<ApplicationView> start(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody StartApplicationRequest body) {
        ApplicationView view = startApplication.execute(CurrentUser.from(jwt), body.categoryId(), body.year());
        return ResponseEntity.created(location(view.id())).eTag(String.valueOf(view.version())).body(view);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('APPLICANT','VERIFIER','ADMISSION_OFFICER')")
    public PageResult<ApplicationView> list(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return queries.search(CurrentUser.from(jwt), status, categoryId, year, sort, PageParams.of(page, size));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('APPLICANT','VERIFIER','ADMISSION_OFFICER')")
    public ResponseEntity<ApplicationView> get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        ApplicationView view = queries.get(CurrentUser.from(jwt), id);
        return ResponseEntity.ok().eTag(String.valueOf(view.version())).body(view);
    }

    /** Send the ETag from your last GET in If-Match. A stale one returns 412, a missing one 428. */
    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('APPLICANT')")
    public ResponseEntity<ApplicationView> update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @RequestHeader(value = HttpHeaders.IF_MATCH, required = false) String ifMatch,
            @Valid @RequestBody UpdateApplicationRequest body) {
        long expectedVersion = ETags.parseVersion(ifMatch);
        ApplicationView view = updateApplicationForm.execute(CurrentUser.from(jwt), id, expectedVersion,
                new FormChanges(body.applicantName(), body.dateOfBirth(), body.parentName()));
        return ResponseEntity.ok().eTag(String.valueOf(view.version())).body(view);
    }

    /** "Submit" is a resource that gets created, not a verb in the URL. */
    @PostMapping("/{id}/submissions")
    @PreAuthorize("hasRole('APPLICANT')")
    public ResponseEntity<ApplicationView> submit(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        ApplicationView view = submitApplication.execute(CurrentUser.from(jwt), id);
        return ResponseEntity.accepted().location(location(view.id())).eTag(String.valueOf(view.version())).body(view);
    }

    private static URI location(UUID id) {
        return URI.create("/api/v1/applications/" + id);
    }
}
