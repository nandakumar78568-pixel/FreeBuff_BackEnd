package com.college.docverify.documents.application;

import com.college.docverify.admission.application.ApplicationLookup;
import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.LinkSigner;
import com.college.docverify.documents.domain.Document;
import com.college.docverify.documents.domain.DocumentRepository;
import com.college.docverify.documents.domain.DocumentStorage;
import com.college.docverify.documents.domain.DocumentVersion;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Short-lived download links. With S3 storage the link is a presigned S3 URL. With local storage
 * the link is a signed public API URL that expires at the same time.
 */
@Service
public class DocumentLinks {

    private final ApplicationLookup applications;
    private final DocumentRepository documents;
    private final DocumentStorage storage;
    private final LinkSigner signer;
    private final AuditRecorder audit;
    private final Clock clock;
    private final long ttlSeconds;

    public DocumentLinks(ApplicationLookup applications, DocumentRepository documents, DocumentStorage storage,
            LinkSigner signer, AuditRecorder audit, Clock clock,
            @Value("${docverify.storage.link-ttl-seconds:300}") long ttlSeconds) {
        this.applications = applications;
        this.documents = documents;
        this.storage = storage;
        this.signer = signer;
        this.audit = audit;
        this.clock = clock;
        this.ttlSeconds = ttlSeconds > 0 ? ttlSeconds : 300;
    }

    /** Only the owner and staff may create a link. Every link is written to the audit trail. */
    @Transactional
    public DocumentLinkView create(CurrentUser me, UUID documentId, Integer versionNo) {
        Document document = load(documentId);
        applications.requireReadable(me, document.getApplicationId());
        int number = versionNo == null ? document.getCurrentVersionNo() : versionNo;
        DocumentVersion version = documents.findVersion(documentId, number)
                .orElseThrow(() -> DocVerifyException.notFound("Document version not found."));
        Duration ttl = Duration.ofSeconds(ttlSeconds);
        Instant expiresAt = clock.instant().plus(ttl);
        Optional<String> presigned = storage.presignedGetUrl(version.getStorageKey(), ttl);
        DocumentLinkView view;
        if (presigned.isPresent()) {
            view = new DocumentLinkView(documentId, number, "s3", presigned.get(), expiresAt);
        } else {
            long expires = expiresAt.getEpochSecond();
            String signature = signer.sign(payload(documentId, number, expires));
            String url = "/api/v1/public/documents/" + documentId + "/content?version=" + number
                    + "&expires=" + expires + "&signature=" + signature;
            view = new DocumentLinkView(documentId, number, "signed", url, expiresAt);
        }
        audit.record(me, "DOCUMENT_LINK_CREATED", "DOCUMENT", documentId,
                "version=" + number + " storage=" + view.storage());
        return view;
    }

    /** Public download with a signed link. No login; the signature and expiry are the permission. */
    @Transactional(readOnly = true)
    public DocumentContent fetchSigned(UUID documentId, Integer versionNo, Long expires, String signature) {
        if (versionNo == null || expires == null || signature == null || signature.isBlank()) {
            throw DocVerifyException.forbidden("Invalid or expired link.");
        }
        if (expires < clock.instant().getEpochSecond()) {
            throw DocVerifyException.forbidden("Invalid or expired link.");
        }
        if (!signer.verify(payload(documentId, versionNo, expires), signature)) {
            throw DocVerifyException.forbidden("Invalid or expired link.");
        }
        DocumentVersion version = documents.findVersion(documentId, versionNo)
                .orElseThrow(() -> DocVerifyException.notFound("Document not found."));
        byte[] bytes = storage.get(version.getStorageKey());
        return new DocumentContent(bytes, version.getMime());
    }

    private static String payload(UUID documentId, int versionNo, long expires) {
        return documentId + ":" + versionNo + ":" + expires;
    }

    private Document load(UUID documentId) {
        return documents.findById(documentId).orElseThrow(() -> DocVerifyException.notFound("Document not found."));
    }
}
