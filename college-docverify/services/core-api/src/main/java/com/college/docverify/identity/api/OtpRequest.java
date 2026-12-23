package com.college.docverify.identity.api;

import jakarta.validation.constraints.NotBlank;

public record OtpRequest(@NotBlank String identifier) {
}
