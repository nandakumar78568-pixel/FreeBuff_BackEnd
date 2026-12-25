package com.college.docverify.documents.infrastructure;

import com.college.docverify.documents.domain.ExtractedField;
import com.college.docverify.documents.domain.ExtractedFieldRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class ExtractedFieldRepositoryAdapter implements ExtractedFieldRepository {

    private final SpringDataExtractedFieldRepository jpa;

    ExtractedFieldRepositoryAdapter(SpringDataExtractedFieldRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<ExtractedField> findByDocument(UUID documentId) {
        return jpa.findAllByDocumentId(documentId);
    }

    @Override
    public List<ExtractedField> saveAll(List<ExtractedField> fields) {
        return jpa.saveAllAndFlush(fields);
    }

    @Override
    public void deleteByDocument(UUID documentId) {
        jpa.deleteByDocumentId(documentId);
        jpa.flush();
    }

    @Override
    public long countByFieldAndValueOutsideApplication(String field, String value, UUID applicationId) {
        if (field == null || value == null || value.isBlank()) {
            return 0;
        }
        return jpa.countByFieldAndValueOutsideApplication(field, value, applicationId);
    }
}
