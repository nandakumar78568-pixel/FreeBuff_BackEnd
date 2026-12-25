package com.college.docverify.findings.application;

import java.util.List;
import java.util.UUID;

/** A finding that another module (validation, AI analysis) wants to raise. A human disposes of it later. */
public record FindingDraft(UUID documentId, FindingCategory category, FindingSeverity severity, String reason,
        List<FindingEvidence> evidence) {
}
