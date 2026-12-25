package com.college.docverify.documents.infrastructure;

import com.college.docverify.documents.domain.ExtractedField;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataExtractedFieldRepository extends JpaRepository<ExtractedField, UUID> {

    List<ExtractedField> findAllByDocumentId(UUID documentId);

    void deleteByDocumentId(UUID documentId);

    @Query("select count(f) from ExtractedField f, Document d "
            + "where f.documentId = d.id and f.field = :field and f.value = :value and d.applicationId <> :applicationId")
    long countByFieldAndValueOutsideApplication(@Param("field") String field, @Param("value") String value,
            @Param("applicationId") UUID applicationId);
}
