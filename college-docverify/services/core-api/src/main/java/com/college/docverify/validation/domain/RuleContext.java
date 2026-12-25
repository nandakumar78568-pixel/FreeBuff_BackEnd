package com.college.docverify.validation.domain;

import com.college.docverify.common.model.DocumentType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Everything the rule engine may look at. The engine never talks to a database or an external service. */
public record RuleContext(String applicantName, LocalDate dateOfBirth, String parentName,
        List<DocumentData> documents, LocalDate today) {

    public Optional<DocumentData> document(DocumentType type) {
        return documents.stream().filter(d -> d.type() == type).findFirst();
    }

    public boolean hasDocument(DocumentType type) {
        return documents.stream().anyMatch(d -> d.type() == type);
    }
}
