package com.college.docverify.documents.application;

import com.college.docverify.admission.application.ApplicationLookup;
import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.model.DocumentType;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.documents.domain.Document;
import com.college.docverify.documents.domain.DocumentRepository;
import com.college.docverify.documents.domain.DocumentStorage;
import com.college.docverify.documents.domain.DocumentVersion;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DocumentQueries {

    private final ApplicationLookup applications;
    private final DocumentRepository documents;
    private final DocumentStorage storage;
    private final AuditRecorder audit;

    public DocumentQueries(ApplicationLookup applications, DocumentRepository documents, DocumentStorage storage,
            AuditRecorder audit) {
        this.applications = applications;
        this.documents = documents;
        this.storage = storage;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<DocumentView> listForApplication(CurrentUser me, UUID applicationId) {
        applications.requireReadable(me, applicationId);
        return documents.findByApplication(applicationId).stream()
                .map(d -> DocumentView.from(d, documents.findVersions(d.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public DocumentView get(CurrentUser me, UUID documentId) {
        Document document = load(documentId);
        applications.requireReadable(me, document.getApplicationId());
        return DocumentView.from(document, documents.findVersions(documentId));
    }

    /**
     * Which document types an application already has. For other modules (the submit check):
     * the caller must already have checked that the user may see this application.
     */
    @Transactional(readOnly = true)
    public Set<DocumentType> presentTypes(UUID applicationId) {
        Set<DocumentType> types = EnumSet.noneOf(DocumentType.class);
        documents.findByApplication(applicationId).forEach(d -> types.add(d.getDocumentType()));
        return types;
    }

    /** Not read-only: every view of a document is written to the audit trail. */
    @Transactional
    public DocumentContent content(CurrentUser me, UUID documentId, Integer versionNo) {
        Document document = load(documentId);
        applications.requireReadable(me, document.getApplicationId());
        int number = versionNo == null ? document.getCurrentVersionNo() : versionNo;
        DocumentVersion version = documents.findVersion(documentId, number)
                .orElseThrow(() -> DocVerifyException.notFound("Document version not found."));
        byte[] bytes = storage.get(version.getStorageKey());
        audit.record(me, "DOCUMENT_VIEWED", "DOCUMENT", documentId, "version=" + number);
        return new DocumentContent(bytes, version.getMime());
    }

    private Document load(UUID documentId) {
        return documents.findById(documentId).orElseThrow(() -> DocVerifyException.notFound("Document not found."));
    }
}