package com.college.docverify.review.application;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain event: a human decided on an application. The notification module writes it to the outbox.
 * outcome is the plain name (APPROVE, REQUEST_CORRECTION, REJECT), so listeners do not need the domain enum.
 */
public record DecisionRecordedEvent(UUID applicationId, UUID decisionId, String outcome, String reason,
        Instant correctionDeadline, UUID reviewerId) {
}
