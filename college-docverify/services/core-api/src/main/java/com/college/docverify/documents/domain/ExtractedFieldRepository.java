package com.college.docverify.documents.domain;

import java.util.List;
import java.util.UUID;

/** Port. Implemented in documents.infrastructure. */
public interface ExtractedFieldRepository {

    List<ExtractedField> findByDocument(UUID documentId);

    List<ExtractedField> saveAll(List<ExtractedField> fields);

    void deleteByDocument(UUID documentId);

    /** Number of extracted values with this field name and value in documents of other applications. */
    long countByFieldAndValueOutsideApplication(String field, String value, UUID applicationId);
}
