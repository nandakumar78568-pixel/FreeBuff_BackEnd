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
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** POST /applications/{id}/documents. */
@Service
public class UploadDocument {

    private final ApplicationLookup applications;
    private final DocumentRepository documents;
    private final DocumentStorage storage;
    private final FileIntake intake;
    private final AuditRecorder audit;
    private final Clock clock;

    public UploadDocument(ApplicationLookup applications, DocumentRepository documents, DocumentStorage storage,
            FileIntake intake, AuditRecorder audit, Clock clock) {
        this.applications = applications;
        this.documents = documents;
        this.storage = storage;
        this.intake = intake;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public DocumentView execute(CurrentUser me, UUID applicationId, DocumentType type, byte[] content) {
        applications.requireEditableByOwner(me, applicationId);
        if (documents.findByApplicationAndType(applicationId, type).isPresent()) {
            throw DocVerifyException.conflict("document-exists", "Document already uploaded",
                    "A " + type + " is already uploaded. Upload a corrected file as a new version instead.");
        }
        FileIntake.Checked file = intake.check(type, content);

        Instant now = clock.instant();
        Document document = documents.save(Document.create(applicationId, type, now));
        // random key, never the original file name. (Files left behind by a failed commit are cleaned up by a job in a later part.)
        String key = "applications/" + applicationId + "/" + UUID.randomUUID();
        storage.put(key, content, file.kind().mime());
        DocumentVersion version = documents.saveVersion(DocumentVersion.of(document.getId(), 1, key, file.sha256(),
                file.kind().mime(), content.length, me.id(), now));
        document.versionAdded(1, now);
        Document saved = documents.save(document);

        audit.record(me, "DOCUMENT_UPLOADED", "DOCUMENT", saved.getId(), "type=" + type + " bytes=" + content.length);
        return DocumentView.from(saved, List.of(version));
    }
}