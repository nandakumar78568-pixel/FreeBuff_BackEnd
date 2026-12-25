package com.college.docverify.findings.api;

import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.findings.application.DispositionFinding;
import com.college.docverify.findings.application.FindingQueries;
import com.college.docverify.findings.application.FindingView;
import com.college.docverify.findings.domain.FindingStatus;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class FindingController {

    private final FindingQueries queries;
    private final DispositionFinding disposition;

    public FindingController(FindingQueries queries, DispositionFinding disposition) {
        this.queries = queries;
        this.disposition = disposition;
    }

    @GetMapping("/applications/{applicationId}/findings")
    @PreAuthorize("hasAnyRole('APPLICANT','VERIFIER','ADMISSION_OFFICER')")
    public List<FindingView> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID applicationId) {
        return queries.listForApplication(CurrentUser.from(jwt), applicationId);
    }

    @GetMapping("/findings/{id}")
    @PreAuthorize("hasAnyRole('APPLICANT','VERIFIER','ADMISSION_OFFICER')")
    public FindingView get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return queries.get(CurrentUser.from(jwt), id);
    }

    /** A verifier confirms or dismisses an OPEN finding. The comment is required. */
    @PatchMapping("/findings/{id}")
    @PreAuthorize("hasRole('VERIFIER')")
    public FindingView dispose(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody DispositionRequest body) {
        FindingStatus status;
        try {
            status = FindingStatus.valueOf(body.status());
        } catch (IllegalArgumentException e) {
            throw DocVerifyException.badRequest("invalid-disposition", "Invalid disposition",
                    "Use CONFIRMED or DISMISSED.");
        }
        return disposition.execute(CurrentUser.from(jwt), id, status, body.comment());
    }
}
