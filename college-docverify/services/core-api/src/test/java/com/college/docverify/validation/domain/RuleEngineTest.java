package com.college.docverify.validation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.college.docverify.common.model.DocumentType;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RuleEngineTest {

    private final RuleEngine engine = new RuleEngine(List.of(
            new RequiredDocumentEvaluator(),
            new MissingFieldEvaluator(),
            new DocumentExpiryEvaluator(),
            new CrossDocumentMatchEvaluator()));

    private static Rule rule(String code, RuleType type, Map<String, Object> params) {
        return new Rule(UUID.randomUUID(), code, code, type, params, "HIGH", 1, true);
    }

    private static DocumentData doc(DocumentType type, FieldData... fields) {
        return new DocumentData(UUID.randomUUID(), type, List.of(fields));
    }

    @Test
    void requiredDocumentFailsWhenMissingAndPassesWhenPresent() {
        RuleContext empty = new RuleContext("Asha", LocalDate.of(2007, 3, 14), "Kumar", List.of(),
                LocalDate.of(2026, 12, 24));
        Rule req = rule("REQ_TC", RuleType.REQUIRED_DOCUMENT, Map.of("documentType", "TRANSFER_CERTIFICATE"));

        assertThat(engine.evaluate(List.of(req), empty).get(0).outcome().outcome()).isEqualTo(ResultOutcome.FAIL);

        RuleContext withTc = new RuleContext("Asha", LocalDate.of(2007, 3, 14), "Kumar",
                List.of(doc(DocumentType.TRANSFER_CERTIFICATE)), LocalDate.of(2026, 12, 24));
        assertThat(engine.evaluate(List.of(req), withTc).get(0).outcome().outcome()).isEqualTo(ResultOutcome.PASS);
    }

    @Test
    void expiryRuleFailsForPastDateAndPassesForFutureDate() {
        Rule expiry = rule("EXPIRY", RuleType.DOCUMENT_EXPIRY,
                Map.of("documentType", "INCOME_CERTIFICATE", "field", "validUntil"));
        LocalDate today = LocalDate.of(2026, 12, 24);

        RuleContext expired = new RuleContext("Asha", null, null,
                List.of(doc(DocumentType.INCOME_CERTIFICATE, new FieldData("validUntil", "2026-03-31", 0.95, 1,
                        List.of(1, 2, 3, 4)))), today);
        assertThat(engine.evaluate(List.of(expiry), expired).get(0).outcome().outcome())
                .isEqualTo(ResultOutcome.FAIL);

        RuleContext valid = new RuleContext("Asha", null, null,
                List.of(doc(DocumentType.INCOME_CERTIFICATE, new FieldData("validUntil", "31-03-2027", 0.95, 1,
                        null))), today);
        assertThat(engine.evaluate(List.of(expiry), valid).get(0).outcome().outcome())
                .isEqualTo(ResultOutcome.PASS);
    }

    @Test
    void crossDocumentMatchComparesNormalisedNameWithApplicationForm() {
        Rule nameRule = rule("NAME", RuleType.CROSS_DOCUMENT_MATCH,
                Map.of("field", "studentName", "applicationField", "applicantName",
                        "documentTypes", List.of("TWELFTH_MARKSHEET", "TRANSFER_CERTIFICATE")));
        RuleContext mismatch = new RuleContext("Asha K", LocalDate.of(2007, 3, 14), "Kumar", List.of(
                doc(DocumentType.TWELFTH_MARKSHEET, new FieldData("studentName", "ASHA  K", 0.97, 1, null)),
                doc(DocumentType.TRANSFER_CERTIFICATE, new FieldData("studentName", "Asha R", 0.93, 1, null))),
                LocalDate.of(2026, 12, 24));

        RuleOutcome outcome = engine.evaluate(List.of(nameRule), mismatch).get(0).outcome();
        assertThat(outcome.outcome()).isEqualTo(ResultOutcome.FAIL);
        assertThat(outcome.evidence()).hasSize(3);

        RuleContext match = new RuleContext("Asha K", LocalDate.of(2007, 3, 14), "Kumar", List.of(
                doc(DocumentType.TWELFTH_MARKSHEET, new FieldData("studentName", "ASHA  K", 0.97, 1, null)),
                doc(DocumentType.TRANSFER_CERTIFICATE, new FieldData("studentName", "asha k", 0.93, 1, null))),
                LocalDate.of(2026, 12, 24));
        assertThat(engine.evaluate(List.of(nameRule), match).get(0).outcome().outcome())
                .isEqualTo(ResultOutcome.PASS);
    }

    @Test
    void missingFieldIsNotApplicableWhenTheDocumentIsAbsent() {
        Rule missing = rule("NAME_FIELD", RuleType.MISSING_FIELD,
                Map.of("documentType", "TWELFTH_MARKSHEET", "field", "studentName"));
        RuleContext context = new RuleContext("Asha", null, null, List.of(), LocalDate.of(2026, 12, 24));
        assertThat(engine.evaluate(List.of(missing), context).get(0).outcome().outcome())
                .isEqualTo(ResultOutcome.NOT_APPLICABLE);
    }
}
