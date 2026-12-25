package com.college.docverify.verification.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of PATCH /verification-requests/{id}: the final document status and the reviewer's note. */
public record ManualResolutionRequest(@NotBlank String status, @NotBlank @Size(max = 1000) String note) {
}
