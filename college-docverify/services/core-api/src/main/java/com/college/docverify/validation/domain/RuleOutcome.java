package com.college.docverify.validation.domain;

import java.util.List;
import java.util.UUID;

/** What one rule evaluator decided, with the evidence for a failure. */
public record RuleOutcome(ResultOutcome outcome, String message, UUID documentId, List<RuleEvidence> evidence) {

    public static RuleOutcome pass(String message) {
        return new RuleOutcome(ResultOutcome.PASS, message, null, List.of());
    }

    public static RuleOutcome notApplicable(String message) {
        return new RuleOutcome(ResultOutcome.NOT_APPLICABLE, message, null, List.of());
    }

    public static RuleOutcome fail(String message, UUID documentId, List<RuleEvidence> evidence) {
        return new RuleOutcome(ResultOutcome.FAIL, message, documentId, evidence == null ? List.of() : evidence);
    }
}
