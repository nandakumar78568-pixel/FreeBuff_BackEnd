package com.college.docverify.documents.domain;

import com.college.docverify.common.model.DocumentType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/** One required document of one application. The files themselves are DocumentVersions; nothing is overwritten. */
@Entity
@Table(name = "documents")
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID applicationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 32)
    private DocumentType documentType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private DocumentStatus status;

    @Column(nullable = false)
    private int currentVersionNo;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    protected Document() {
    }

    public static Document create(UUID applicationId, DocumentType type, Instant now) {
        Document document = new Document();
        document.applicationId = applicationId;
        document.documentType = type;
        document.status = DocumentStatus.VERIFICATION_PENDING;
        document.currentVersionNo = 0;
        document.createdAt = now;
        document.updatedAt = now;
        return document;
    }

    public int nextVersionNo() {
        return currentVersionNo + 1;
    }

    /** A new file was stored: it becomes the current version and has to be verified again. */
    public void versionAdded(int versionNo, Instant now) {
        this.currentVersionNo = versionNo;
        this.status = DocumentStatus.VERIFICATION_PENDING;
        this.updatedAt = now;
    }

    /** Moves the document to a new verification status (for example after validation or source check). */
    public void changeStatus(DocumentStatus status, Instant now) {
        this.status = status;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getApplicationId() {
        return applicationId;
    }

    public DocumentType getDocumentType() {
        return documentType;
    }

    public DocumentStatus getStatus() {
        return status;
    }

    public int getCurrentVersionNo() {
        return currentVersionNo;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}