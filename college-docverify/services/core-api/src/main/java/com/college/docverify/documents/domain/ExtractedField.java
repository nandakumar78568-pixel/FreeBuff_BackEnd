package com.college.docverify.documents.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * One field read from a document by the AI service (OCR). Confidence and page position let the
 * review screen highlight the evidence on the page.
 */
@Entity
@Table(name = "extracted_fields")
public class ExtractedField {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "document_id", nullable = false, updatable = false)
    private UUID documentId;

    @Column(name = "version_id", nullable = false, updatable = false)
    private UUID versionId;

    @Column(name = "field_name", nullable = false, updatable = false, length = 80)
    private String field;

    @Column(updatable = false)
    private String value;

    @Column(updatable = false)
    private Double confidence;

    @Column(updatable = false)
    private Integer page;

    @Column(name = "box_x", updatable = false)
    private Integer boxX;

    @Column(name = "box_y", updatable = false)
    private Integer boxY;

    @Column(name = "box_w", updatable = false)
    private Integer boxW;

    @Column(name = "box_h", updatable = false)
    private Integer boxH;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ExtractedField() {
    }

    public static ExtractedField of(UUID documentId, UUID versionId, String field, String value, Double confidence,
            Integer page, Integer boxX, Integer boxY, Integer boxW, Integer boxH, Instant now) {
        ExtractedField f = new ExtractedField();
        f.documentId = documentId;
        f.versionId = versionId;
        f.field = field;
        f.value = value;
        f.confidence = confidence;
        f.page = page;
        f.boxX = boxX;
        f.boxY = boxY;
        f.boxW = boxW;
        f.boxH = boxH;
        f.createdAt = now;
        return f;
    }

    public UUID getId() {
        return id;
    }

    public UUID getDocumentId() {
        return documentId;
    }

    public UUID getVersionId() {
        return versionId;
    }

    public String getField() {
        return field;
    }

    public String getValue() {
        return value;
    }

    public Double getConfidence() {
        return confidence;
    }

    public Integer getPage() {
        return page;
    }

    public Integer getBoxX() {
        return boxX;
    }

    public Integer getBoxY() {
        return boxY;
    }

    public Integer getBoxW() {
        return boxW;
    }

    public Integer getBoxH() {
        return boxH;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
