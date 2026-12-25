package com.college.docverify.reporting.api;

import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.reporting.application.CertificateQueries;
import com.college.docverify.reporting.application.CertificateView;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The public check code of one application, for the applicant owner and staff. */
@RestController
@RequestMapping("/api/v1")
public class CertificateController {

    private final CertificateQueries queries;

    public CertificateController(CertificateQueries queries) {
        this.queries = queries;
    }

    @GetMapping("/applications/{applicationId}/certificate")
    @PreAuthorize("hasAnyRole('APPLICANT','VERIFIER','ADMISSION_OFFICER','ADMIN','AUDITOR')")
    public CertificateView certificate(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID applicationId) {
        return queries.forApplication(CurrentUser.from(jwt), applicationId);
    }
}
