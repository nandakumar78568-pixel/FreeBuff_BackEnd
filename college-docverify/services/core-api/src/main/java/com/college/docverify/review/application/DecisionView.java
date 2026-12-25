package com.college.docverify.review.application;

import com.college.docverify.review.domain.Decision;
import com.college.docverify.review.domain.DecisionOutcome;
import java.time.Instant;
import java.util.UUID;

/** A human decision as returned by the API. */
public record DecisionView(UUID id, UUID applicationId, UUID reviewerId, DecisionOutcome outcome, String reason,
        Instant correctionDeadline, Instant decidedAt) {

    static DecisionView from(Decision d) {
        return new DecisionView(d.getId(), d.getApplicationId(), d.getReviewerId(), d.getOutcome(), d.getReason(),
                d.getCorrectionDeadline(), d.getDecidedAt());
    }
}
