package com.college.docverify.documents.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** One stored file. The storage key is random and never contains the original file name. */
@Entity
@Table(name = "document_versions")
public class DocumentVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID documentId;

    @Column(nullable = false, updatable = false)
    private int versionNo;

    @Column(nullable = false, updatable = false, length = 200)
    private String storageKey;

    @Column(nullable = false, updatable = false, length = 64)
    private String sha256;

    @Column(nullable = false, updatable = false, length = 100)
    private String mime;

    @Column(nullable = false, updatable = false)
    private long sizeBytes;

    @Column(nullable = false, updatable = false)
    private UUID uploadedBy;

    @Column(nullable = false, updatable = false)
    private Instant uploadedAt;

    protected DocumentVersion() {
    }

    public static DocumentVersion of(UUID documentId, int versionNo, String storageKey, String sha256, String mime,
            long sizeBytes, UUID uploadedBy, Instant now) {
        DocumentVersion v = new DocumentVersion();
        v.documentId = documentId;
        v.versionNo = versionNo;
        v.storageKey = storageKey;
        v.sha256 = sha256;
        v.mime = mime;
        v.sizeBytes = sizeBytes;
        v.uploadedBy = uploadedBy;
        v.uploadedAt = now;
        return v;
    }

    public UUID getId() {
        return id;
    }

    public UUID getDocumentId() {
        return documentId;
    }

    public int getVersionNo() {
        return versionNo;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public String getSha256() {
        return sha256;
    }

    public String getMime() {
        return mime;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public UUID getUploadedBy() {
        return uploadedBy;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }
}