package com.college.docverify.validation.domain;

import com.college.docverify.common.model.DocumentType;

/** Rule type REQUIRED_DOCUMENT: params {"documentType": "TWELFTH_MARKSHEET"}. */
public class RequiredDocumentEvaluator implements RuleEvaluator {

    @Override
    public RuleType type() {
        return RuleType.REQUIRED_DOCUMENT;
    }

    @Override
    public RuleOutcome evaluate(Rule rule, RuleContext context) {
        DocumentType type = RuleParams.documentType(rule, "documentType");
        if (type == null) {
            return RuleOutcome.notApplicable("Rule has no valid documentType parameter.");
        }
        if (context.hasDocument(type)) {
            return RuleOutcome.pass(type + " is present.");
        }
        return RuleOutcome.fail("Required document is missing: " + type, null, null);
    }
}
