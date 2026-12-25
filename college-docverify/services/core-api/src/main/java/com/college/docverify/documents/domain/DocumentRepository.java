package com.college.docverify.documents.domain;

import com.college.docverify.common.model.DocumentType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port. Implemented in documents.infrastructure. */
public interface DocumentRepository {

    Document save(Document document);

    Optional<Document> findById(UUID id);

    List<Document> findByApplication(UUID applicationId);

    Optional<Document> findByApplicationAndType(UUID applicationId, DocumentType type);

    void delete(Document document);

    DocumentVersion saveVersion(DocumentVersion version);

    List<DocumentVersion> findVersions(UUID documentId);

    Optional<DocumentVersion> findVersion(UUID documentId, int versionNo);

    void deleteVersions(UUID documentId);

    /** True when a file with this sha256 exists in a document of a different application. */
    boolean isShaInOtherApplication(String sha256, UUID applicationId);
}
