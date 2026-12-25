package com.college.docverify.validation.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import com.college.docverify.validation.domain.Rule;
import com.college.docverify.validation.domain.RuleRepository;
import com.college.docverify.validation.domain.RuleType;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * POST /rules (new rule code) and PUT /rules/{code} (new version of an existing rule).
 * Old versions stay inactive, so every validation result keeps pointing to the version that produced it.
 */
@Service
public class PublishRule {

    private static final Set<String> SEVERITIES = Set.of("LOW", "MEDIUM", "HIGH");

    private final RuleRepository rules;
    private final AuditRecorder audit;

    public PublishRule(RuleRepository rules, AuditRecorder audit) {
        this.rules = rules;
        this.audit = audit;
    }

    @Transactional
    public RuleView create(CurrentUser me, String code, String name, RuleType type,
            Map<String, Object> params, String severity) {
        requireAdmin(me);
        String normalisedCode = validateCode(code);
        if (rules.findActiveByCode(normalisedCode).isPresent()) {
            throw DocVerifyException.conflict("rule-exists", "Rule exists",
                    "A rule with code " + normalisedCode + " exists. Use PUT /rules/" + normalisedCode
                            + " to publish a new version.");
        }
        return publish(normalisedCode, name, type, params, severity, me);
    }

    @Transactional
    public RuleView replace(CurrentUser me, String code, String name, RuleType type,
            Map<String, Object> params, String severity) {
        requireAdmin(me);
        String normalisedCode = validateCode(code);
        if (rules.findActiveByCode(normalisedCode).isEmpty()) {
            throw DocVerifyException.notFound("Rule not found: " + normalisedCode);
        }
        return publish(normalisedCode, name, type, params, severity, me);
    }

    private RuleView publish(String code, String name, RuleType type, Map<String, Object> params, String severity,
            CurrentUser me) {
        if (name == null || name.isBlank()) {
            throw DocVerifyException.badRequest("name-required", "Name required", "Give the rule a name.");
        }
        if (type == null) {
            throw DocVerifyException.badRequest("type-required", "Type required",
                    "Use one of REQUIRED_DOCUMENT, MISSING_FIELD, DOCUMENT_EXPIRY, CROSS_DOCUMENT_MATCH.");
        }
        String normalisedSeverity = severity == null ? "MEDIUM" : severity.trim().toUpperCase();
        if (!SEVERITIES.contains(normalisedSeverity)) {
            throw DocVerifyException.badRequest("invalid-severity", "Invalid severity", "Use LOW, MEDIUM or HIGH.");
        }
        Map<String, Object> safeParams = params == null ? Map.of() : new LinkedHashMap<>(params);
        int version = rules.maxVersionFor(code) + 1;
        rules.deactivateAllFor(code);
        Rule saved = rules.save(new Rule(null, code, name.trim(), type, safeParams, normalisedSeverity, version, true));
        audit.record(me, "RULE_PUBLISHED", "RULE", saved.id(), "code=" + code + " version=" + version);
        return RuleView.from(saved);
    }

    private static void requireAdmin(CurrentUser me) {
        if (!me.is(Role.ADMIN)) {
            throw DocVerifyException.forbidden("Only an admin can change rules.");
        }
    }

    private static String validateCode(String code) {
        if (code == null || !code.trim().matches("[A-Z][A-Z0-9_]{2,63}")) {
            throw DocVerifyException.badRequest("invalid-rule-code", "Invalid rule code",
                    "Use 3 to 64 characters: capital letters, digits and underscores (for example NAME_MISMATCH).");
        }
        return code.trim();
    }
}
