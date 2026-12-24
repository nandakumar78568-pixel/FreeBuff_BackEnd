package com.college.docverify.consent.api;

import com.college.docverify.common.model.ConsentPurpose;
import jakarta.validation.constraints.NotNull;

public record GrantConsentRequest(@NotNull ConsentPurpose purpose) {
}