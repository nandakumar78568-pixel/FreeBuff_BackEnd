package com.college.docverify.findings.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record FindingView(UUID id, UUID applicationId, UUID runId, UUID documentId, FindingCategory category,
        FindingSeverity severity, String status, boolean advisory, String reason, List<FindingEvidence> evidence,
        UUID reviewedBy, Instant reviewedAt, String reviewComment, Instant createdAt) {
}
