package com.college.docverify.documents.application;

import com.college.docverify.common.model.DocumentType;
import com.college.docverify.documents.domain.DocumentStatus;
import java.util.UUID;

/** What other modules need to know about one document: its type, status and current stored file. */
public record DocumentSnapshot(UUID documentId, UUID applicationId, DocumentType type, DocumentStatus status,
        UUID versionId, int versionNo, String storageKey, String sha256, String mime) {
}
