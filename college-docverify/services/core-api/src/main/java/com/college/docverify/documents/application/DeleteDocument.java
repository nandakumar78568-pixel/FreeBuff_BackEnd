package com.college.docverify.documents.application;

import com.college.docverify.admission.application.ApplicationLookup;
import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.documents.domain.Document;
import com.college.docverify.documents.domain.DocumentRepository;
import com.college.docverify.documents.domain.DocumentStorage;
import com.college.docverify.documents.domain.DocumentVersion;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** DELETE /documents/{id}: only while the application is still editable (before submission). */
@Service
public class DeleteDocument {

    private static final Logger log = LoggerFactory.getLogger(DeleteDocument.class);

    private final ApplicationLookup applications;
    private final DocumentRepository documents;
    private final DocumentStorage storage;
    private final AuditRecorder audit;

    public DeleteDocument(ApplicationLookup applications, DocumentRepository documents, DocumentStorage storage,
            AuditRecorder audit) {
        this.applications = applications;
        this.documents = documents;
        this.storage = storage;
        this.audit = audit;
    }

    @Transactional
    public void execute(CurrentUser me, UUID documentId) {
        Document document = documents.findById(documentId)
                .orElseThrow(() -> DocVerifyException.notFound("Document not found."));
        applications.requireEditableByOwner(me, document.getApplicationId());

        List<DocumentVersion> versions = documents.findVersions(documentId);
        documents.deleteVersions(documentId);
        documents.delete(document);
        for (DocumentVersion version : versions) {
            try {
                storage.delete(version.getStorageKey());
            } catch (RuntimeException e) {
                log.warn("Could not delete stored file {}", version.getStorageKey(), e);
            }
        }
        audit.record(me, "DOCUMENT_DELETED", "DOCUMENT", documentId, "type=" + document.getDocumentType());
    }
}