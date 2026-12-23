package com.college.docverify.admission.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record StartApplicationRequest(
        @NotNull UUID categoryId,
        @NotNull @Min(2000) @Max(2100) Integer year) {
}
