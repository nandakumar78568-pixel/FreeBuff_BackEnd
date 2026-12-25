package com.college.docverify.reporting.api;

import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.reporting.application.DashboardQueries;
import com.college.docverify.reporting.application.DashboardSummaryView;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Staff dashboard. Applicants and service tokens are not allowed. */
@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardQueries queries;

    public DashboardController(DashboardQueries queries) {
        this.queries = queries;
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('VERIFIER','ADMISSION_OFFICER','ADMIN','AUDITOR')")
    public DashboardSummaryView summary(@AuthenticationPrincipal Jwt jwt) {
        return queries.summary(CurrentUser.from(jwt));
    }
}
