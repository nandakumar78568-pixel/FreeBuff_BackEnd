package com.college.docverify.review.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** Body of POST /applications/{id}/decisions. correctionDeadline is required for REQUEST_CORRECTION. */
public record DecisionRequest(@NotBlank String outcome, @NotBlank @Size(max = 2000) String reason,
        Instant correctionDeadline) {
}
