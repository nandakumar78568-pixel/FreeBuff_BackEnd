package com.college.docverify.documents.application;

import com.college.docverify.admission.application.ApplicationLookup;
import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.documents.domain.Document;
import com.college.docverify.documents.domain.DocumentRepository;
import com.college.docverify.documents.domain.DocumentStorage;
import com.college.docverify.documents.domain.DocumentVersion;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** POST /documents/{id}/versions: a corrected file is a new version, nothing is overwritten. */
@Service
public class ReplaceDocument {

    private final ApplicationLookup applications;
    private final DocumentRepository documents;
    private final DocumentStorage storage;
    private final FileIntake intake;
    private final AuditRecorder audit;
    private final Clock clock;

    public ReplaceDocument(ApplicationLookup applications, DocumentRepository documents, DocumentStorage storage,
            FileIntake intake, AuditRecorder audit, Clock clock) {
        this.applications = applications;
        this.documents = documents;
        this.storage = storage;
        this.intake = intake;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public DocumentView execute(CurrentUser me, UUID documentId, byte[] content) {
        Document document = documents.findById(documentId)
                .orElseThrow(() -> DocVerifyException.notFound("Document not found."));
        applications.requireEditableByOwner(me, document.getApplicationId());
        FileIntake.Checked file = intake.check(document.getDocumentType(), content);

        Instant now = clock.instant();
        int versionNo = document.nextVersionNo();
        String key = "applications/" + document.getApplicationId() + "/" + UUID.randomUUID();
        storage.put(key, content, file.kind().mime());
        documents.saveVersion(DocumentVersion.of(document.getId(), versionNo, key, file.sha256(),
                file.kind().mime(), content.length, me.id(), now));
        document.versionAdded(versionNo, now);
        Document saved = documents.save(document);

        audit.record(me, "DOCUMENT_VERSION_ADDED", "DOCUMENT", saved.getId(), "version=" + versionNo);
        return DocumentView.from(saved, documents.findVersions(saved.getId()));
    }
}