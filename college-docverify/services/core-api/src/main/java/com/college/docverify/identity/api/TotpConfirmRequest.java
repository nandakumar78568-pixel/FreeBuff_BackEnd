package com.college.docverify.identity.api;

import jakarta.validation.constraints.NotBlank;

public record TotpConfirmRequest(@NotBlank String email, @NotBlank String password, @NotBlank String code) {
}