package com.college.docverify.validation.domain;

import com.college.docverify.common.model.DocumentType;
import java.util.List;
import java.util.Optional;

/** Rule type MISSING_FIELD: params {"documentType": "...", "field": "studentName"}. */
public class MissingFieldEvaluator implements RuleEvaluator {

    @Override
    public RuleType type() {
        return RuleType.MISSING_FIELD;
    }

    @Override
    public RuleOutcome evaluate(Rule rule, RuleContext context) {
        DocumentType type = RuleParams.documentType(rule, "documentType");
        String field = RuleParams.string(rule, "field");
        if (type == null || field == null || field.isBlank()) {
            return RuleOutcome.notApplicable("Rule has no valid documentType or field parameter.");
        }
        Optional<DocumentData> document = context.document(type);
        if (document.isEmpty()) {
            return RuleOutcome.notApplicable(type + " has not been uploaded.");
        }
        DocumentData data = document.get();
        Optional<FieldData> value = data.field(field);
        if (value.isPresent() && value.get().value() != null && !value.get().value().isBlank()) {
            return RuleOutcome.pass(type + " has " + field + ".");
        }
        List<RuleEvidence> evidence = value
                .map(f -> List.of(new RuleEvidence(data.documentId(), field, f.value(), f.page(), f.box(),
                        f.confidence())))
                .orElseGet(List::of);
        return RuleOutcome.fail("Field " + field + " was not found on " + type, data.documentId(), evidence);
    }
}
