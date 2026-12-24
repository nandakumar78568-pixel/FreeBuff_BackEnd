package com.college.docverify.documents.infrastructure;

import com.college.docverify.common.model.DocumentType;
import com.college.docverify.documents.domain.Document;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataDocumentRepository extends JpaRepository<Document, UUID> {

    List<Document> findAllByApplicationIdOrderByCreatedAtAsc(UUID applicationId);

    Optional<Document> findByApplicationIdAndDocumentType(UUID applicationId, DocumentType documentType);
}