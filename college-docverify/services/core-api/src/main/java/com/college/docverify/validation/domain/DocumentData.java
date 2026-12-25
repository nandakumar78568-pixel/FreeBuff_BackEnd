package com.college.docverify.validation.domain;

import com.college.docverify.common.model.DocumentType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** One document of the application and the fields extracted from it so far. */
public record DocumentData(UUID documentId, DocumentType type, List<FieldData> fields) {

    public Optional<FieldData> field(String name) {
        return fields.stream().filter(f -> f.field().equalsIgnoreCase(name)).findFirst();
    }
}
