package com.college.docverify.documents.application;

import com.college.docverify.common.model.DocumentType;
import com.college.docverify.documents.domain.Document;
import com.college.docverify.documents.domain.DocumentStatus;
import com.college.docverify.documents.domain.DocumentVersion;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DocumentView(UUID id, UUID applicationId, DocumentType type, DocumentStatus status, int currentVersion,
        List<VersionView> versions, Instant createdAt, Instant updatedAt) {

    public record VersionView(int versionNo, String mime, long sizeBytes, String sha256, Instant uploadedAt) {
    }

    static DocumentView from(Document d, List<DocumentVersion> versions) {
        List<VersionView> views = versions.stream()
                .map(v -> new VersionView(v.getVersionNo(), v.getMime(), v.getSizeBytes(), v.getSha256(), v.getUploadedAt()))
                .toList();
        return new DocumentView(d.getId(), d.getApplicationId(), d.getDocumentType(), d.getStatus(),
                d.getCurrentVersionNo(), views, d.getCreatedAt(), d.getUpdatedAt());
    }
}