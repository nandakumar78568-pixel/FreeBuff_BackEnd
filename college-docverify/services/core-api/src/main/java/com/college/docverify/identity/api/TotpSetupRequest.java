package com.college.docverify.identity.api;

import jakarta.validation.constraints.NotBlank;

public record TotpSetupRequest(@NotBlank String email, @NotBlank String password) {
}