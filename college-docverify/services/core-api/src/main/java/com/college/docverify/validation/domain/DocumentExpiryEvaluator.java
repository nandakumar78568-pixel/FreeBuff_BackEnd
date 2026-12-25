package com.college.docverify.validation.domain;

import com.college.docverify.common.model.DocumentType;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;

/** Rule type DOCUMENT_EXPIRY: params {"documentType": "INCOME_CERTIFICATE", "field": "validUntil"}. */
public class DocumentExpiryEvaluator implements RuleEvaluator {

    private static final List<DateTimeFormatter> FORMATS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"));

    @Override
    public RuleType type() {
        return RuleType.DOCUMENT_EXPIRY;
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
        if (value.isEmpty() || value.get().value() == null || value.get().value().isBlank()) {
            return RuleOutcome.notApplicable(type + " has no " + field + " value yet.");
        }
        FieldData fieldData = value.get();
        LocalDate expiry = parseDate(fieldData.value());
        List<RuleEvidence> evidence = List.of(new RuleEvidence(data.documentId(), field, fieldData.value(),
                fieldData.page(), fieldData.box(), fieldData.confidence()));
        if (expiry == null) {
            return RuleOutcome.fail("Expiry date on " + type + " could not be read: " + fieldData.value(),
                    data.documentId(), evidence);
        }
        if (expiry.isBefore(context.today())) {
            return RuleOutcome.fail("The " + type + " expired on " + expiry + ".", data.documentId(), evidence);
        }
        return RuleOutcome.pass("The " + type + " is valid until " + expiry + ".");
    }

    static LocalDate parseDate(String raw) {
        String text = raw == null ? "" : raw.trim();
        for (DateTimeFormatter format : FORMATS) {
            try {
                return LocalDate.parse(text, format);
            } catch (DateTimeParseException ignored) {
                // try the next format
            }
        }
        return null;
    }
}
