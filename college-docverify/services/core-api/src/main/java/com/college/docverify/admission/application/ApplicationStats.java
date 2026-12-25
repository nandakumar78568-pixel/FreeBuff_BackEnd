package com.college.docverify.admission.application;

import java.util.Map;

/** Counts for the dashboard. Status and category are plain strings, so other modules do not need the enums. */
public record ApplicationStats(long total, Map<String, Long> byStatus, Map<String, Long> byCategory) {
}
