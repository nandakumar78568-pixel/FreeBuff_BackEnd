package com.college.docverify.review.api;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** Body of POST /applications/{id}/assignments. */
public record AssignmentRequest(@NotNull UUID reviewerId) {
}
