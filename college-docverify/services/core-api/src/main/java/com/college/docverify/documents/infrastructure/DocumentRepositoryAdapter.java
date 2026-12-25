package com.college.docverify.documents.infrastructure;

import com.college.docverify.common.model.DocumentType;
import com.college.docverify.documents.domain.Document;
import com.college.docverify.documents.domain.DocumentRepository;
import com.college.docverify.documents.domain.DocumentVersion;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class DocumentRepositoryAdapter implements DocumentRepository {

    private final SpringDataDocumentRepository documents;
    private final SpringDataDocumentVersionRepository versions;

    DocumentRepositoryAdapter(SpringDataDocumentRepository documents, SpringDataDocumentVersionRepository versions) {
        this.documents = documents;
        this.versions = versions;
    }

    @Override
    public Document save(Document document) {
        return documents.saveAndFlush(document);
    }

    @Override
    public Optional<Document> findById(UUID id) {
        return documents.findById(id);
    }

    @Override
    public List<Document> findByApplication(UUID applicationId) {
        return documents.findAllByApplicationIdOrderByCreatedAtAsc(applicationId);
    }

    @Override
    public Optional<Document> findByApplicationAndType(UUID applicationId, DocumentType type) {
        return documents.findByApplicationIdAndDocumentType(applicationId, type);
    }

    @Override
    public void delete(Document document) {
        documents.delete(document);
        documents.flush();
    }

    @Override
    public DocumentVersion saveVersion(DocumentVersion version) {
        return versions.saveAndFlush(version);
    }

    @Override
    public List<DocumentVersion> findVersions(UUID documentId) {
        return versions.findAllByDocumentIdOrderByVersionNoAsc(documentId);
    }

    @Override
    public Optional<DocumentVersion> findVersion(UUID documentId, int versionNo) {
        return versions.findByDocumentIdAndVersionNo(documentId, versionNo);
    }

    @Override
    public void deleteVersions(UUID documentId) {
        versions.deleteByDocumentId(documentId);
        versions.flush();
    }

    @Override
    public boolean isShaInOtherApplication(String sha256, UUID applicationId) {
        if (sha256 == null || sha256.isBlank()) {
            return false;
        }
        return versions.existsShaInOtherApplication(sha256, applicationId);
    }
}
