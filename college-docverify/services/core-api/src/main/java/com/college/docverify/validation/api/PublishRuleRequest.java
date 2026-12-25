package com.college.docverify.validation.api;

import com.college.docverify.validation.domain.RuleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

public record PublishRuleRequest(@NotBlank String code, @NotBlank String name, @NotNull RuleType type,
        @NotNull Map<String, Object> params, @NotBlank String severity) {
}
