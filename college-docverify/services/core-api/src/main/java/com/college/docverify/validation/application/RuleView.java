package com.college.docverify.validation.application;

import com.college.docverify.validation.domain.Rule;
import com.college.docverify.validation.domain.RuleType;
import java.util.Map;
import java.util.UUID;

public record RuleView(UUID id, String code, String name, RuleType type, Map<String, Object> params,
        String severity, int version, boolean active) {

    static RuleView from(Rule rule) {
        return new RuleView(rule.id(), rule.code(), rule.name(), rule.type(), rule.params(), rule.severity(),
                rule.version(), rule.active());
    }
}
