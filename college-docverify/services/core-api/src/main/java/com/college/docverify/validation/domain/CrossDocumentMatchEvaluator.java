package com.college.docverify.validation.domain;

import com.college.docverify.common.model.DocumentType;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Rule type CROSS_DOCUMENT_MATCH: compares one extracted field across the selected documents and
 * the application form. Params: {"field": "studentName", "applicationField": "applicantName",
 * "documentTypes": ["TWELFTH_MARKSHEET", "TRANSFER_CERTIFICATE"]}.
 */
public class CrossDocumentMatchEvaluator implements RuleEvaluator {

    @Override
    public RuleType type() {
        return RuleType.CROSS_DOCUMENT_MATCH;
    }

    @Override
    public RuleOutcome evaluate(Rule rule, RuleContext context) {
        String field = RuleParams.string(rule, "field");
        String applicationField = RuleParams.string(rule, "applicationField");
        if (field == null || field.isBlank() || applicationField == null || applicationField.isBlank()) {
            return RuleOutcome.notApplicable("Rule has no valid field or applicationField parameter.");
        }
        List<DocumentType> types = RuleParams.documentTypes(rule, "documentTypes");
        if (types.isEmpty()) {
            types = context.documents().stream().map(DocumentData::type).distinct().toList();
        }

        List<RuleEvidence> evidence = new ArrayList<>();
        List<String> values = new ArrayList<>();
        List<String> sources = new ArrayList<>();

        String formValue = formValue(applicationField, context);
        if (formValue != null && !formValue.isBlank()) {
            values.add(normalize(field, formValue));
            sources.add("application form");
            evidence.add(new RuleEvidence(null, applicationField, formValue, null, null, null));
        }
        for (DocumentData document : context.documents()) {
            if (!types.contains(document.type())) {
                continue;
            }
            Optional<FieldData> extracted = document.field(field);
            if (extracted.isEmpty() || extracted.get().value() == null || extracted.get().value().isBlank()) {
                continue;
            }
            FieldData f = extracted.get();
            values.add(normalize(field, f.value()));
            sources.add(document.type().name());
            evidence.add(new RuleEvidence(document.documentId(), field, f.value(), f.page(), f.box(), f.confidence()));
        }
        if (values.size() < 2) {
            return RuleOutcome.notApplicable("Not enough values to compare " + field + " yet.");
        }
        String first = values.get(0);
        for (int i = 1; i < values.size(); i++) {
            if (!Objects.equals(first, values.get(i))) {
                UUID documentId = evidence.stream().map(RuleEvidence::documentId).filter(Objects::nonNull)
                        .findFirst().orElse(null);
                return RuleOutcome.fail(field + " differs between " + String.join(" and ", sources) + ".",
                        documentId, evidence);
            }
        }
        return RuleOutcome.pass(field + " matches across " + String.join(", ", sources) + ".");
    }

    private static String formValue(String applicationField, RuleContext context) {
        return switch (applicationField) {
            case "applicantName" -> context.applicantName();
            case "parentName" -> context.parentName();
            case "dateOfBirth" -> context.dateOfBirth() == null ? null : context.dateOfBirth().toString();
            default -> null;
        };
    }

    private static String normalize(String field, String raw) {
        String text = raw.trim();
        if (field.toLowerCase(Locale.ROOT).contains("date")) {
            LocalDate date = DocumentExpiryEvaluator.parseDate(text);
            if (date != null) {
                return date.toString();
            }
        }
        return text.replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
