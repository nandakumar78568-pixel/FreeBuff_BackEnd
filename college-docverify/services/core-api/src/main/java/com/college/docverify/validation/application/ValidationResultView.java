package com.college.docverify.validation.application;

import com.college.docverify.validation.domain.ResultOutcome;
import com.college.docverify.validation.domain.ValidationResult;
import java.util.UUID;

public record ValidationResultView(String ruleCode, int ruleVersion, String ruleName, ResultOutcome outcome,
        String message, UUID documentId) {

    static ValidationResultView from(ValidationResult r) {
        return new ValidationResultView(r.getRuleCode(), r.getRuleVersion(), r.getRuleName(), r.getOutcome(),
                r.getMessage(), r.getDocumentId());
    }
}
