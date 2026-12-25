package com.college.docverify.reporting.application;

import java.time.Instant;
import java.util.Map;

/** Counts for the staff dashboard. No personal data, only numbers. */
public record DashboardSummaryView(Instant generatedAt, long totalApplications,
        Map<String, Long> applicationsByStatus, Map<String, Long> applicationsByCategory,
        long pendingReviews, long openFindings, Map<String, Long> openFindingsBySeverity,
        Map<String, Long> verificationRequestsByStatus, long manualVerificationQueue) {
}
