package com.college.docverify.findings.api;

import jakarta.validation.constraints.NotBlank;

public record DispositionRequest(@NotBlank String status, @NotBlank String comment) {
}
