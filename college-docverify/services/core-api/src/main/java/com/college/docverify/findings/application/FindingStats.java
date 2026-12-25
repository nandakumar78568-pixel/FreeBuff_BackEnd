package com.college.docverify.findings.application;

import java.util.Map;

/** Open finding counts by severity for the dashboard. */
public record FindingStats(Map<String, Long> openBySeverity) {

    public long openTotal() {
        return openBySeverity.values().stream().mapToLong(Long::longValue).sum();
    }
}
