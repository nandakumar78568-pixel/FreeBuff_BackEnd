package com.college.docverify.validation.domain;

import java.util.Map;
import java.util.UUID;

/** One version of an admin-managed rule. Rules are data: the engine never hard-codes them. */
public record Rule(UUID id, String code, String name, RuleType type, Map<String, Object> params, String severity,
        int version, boolean active) {
}
