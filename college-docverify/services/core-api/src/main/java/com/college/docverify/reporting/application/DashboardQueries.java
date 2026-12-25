package com.college.docverify.reporting.application;

import com.college.docverify.admission.application.ApplicationQueries;
import com.college.docverify.admission.application.ApplicationStats;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.findings.application.FindingQueries;
import com.college.docverify.findings.application.FindingStats;
import com.college.docverify.verification.application.VerificationQueries;
import com.college.docverify.verification.application.VerificationStats;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** GET /api/v1/dashboard/summary. Reads only through other modules' application packages. */
@Service
public class DashboardQueries {

    private static final Set<String> WAITING = Set.of("SUBMITTED", "PROCESSING", "UNDER_REVIEW");

    private final ApplicationQueries applications;
    private final FindingQueries findings;
    private final VerificationQueries verification;
    private final Clock clock;

    public DashboardQueries(ApplicationQueries applications, FindingQueries findings,
            VerificationQueries verification, Clock clock) {
        this.applications = applications;
        this.findings = findings;
        this.verification = verification;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryView summary(CurrentUser me) {
        if (!me.role().isStaff()) {
            throw DocVerifyException.forbidden("Your role cannot read the dashboard.");
        }
        ApplicationStats appStats = applications.stats();
        FindingStats findingStats = findings.stats();
        VerificationStats verificationStats = verification.stats();
        long pendingReviews = appStats.byStatus().entrySet().stream()
                .filter(e -> WAITING.contains(e.getKey()))
                .mapToLong(Map.Entry::getValue)
                .sum();
        long manualQueue = verificationStats.byStatus().getOrDefault("MANUAL_REVIEW_REQUIRED", 0L);
        Instant now = clock.instant();
        return new DashboardSummaryView(now, appStats.total(), appStats.byStatus(), appStats.byCategory(),
                pendingReviews, findingStats.openTotal(), findingStats.openBySeverity(),
                verificationStats.byStatus(), manualQueue);
    }
}
