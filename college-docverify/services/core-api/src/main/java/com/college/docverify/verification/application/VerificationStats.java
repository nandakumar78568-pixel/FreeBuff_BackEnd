package com.college.docverify.verification.application;

import java.util.Map;

/** Verification request counts by status for the dashboard. */
public record VerificationStats(Map<String, Long> byStatus) {
}
