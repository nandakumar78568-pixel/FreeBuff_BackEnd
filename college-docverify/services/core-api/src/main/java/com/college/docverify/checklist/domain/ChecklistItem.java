package com.college.docverify.checklist.domain;

import com.college.docverify.common.model.DocumentType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "checklist_items")
public class ChecklistItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private DocumentType documentType;

    @Column(nullable = false)
    private boolean required;

    @Column(nullable = false)
    private int sortOrder;

    @Column(length = 200)
    private String description;

    protected ChecklistItem() {
    }

    public static ChecklistItem of(DocumentType documentType, boolean required, int sortOrder, String description) {
        ChecklistItem item = new ChecklistItem();
        item.documentType = documentType;
        item.required = required;
        item.sortOrder = sortOrder;
        item.description = description;
        return item;
    }

    public UUID getId() {
        return id;
    }

    public DocumentType getDocumentType() {
        return documentType;
    }

    public boolean isRequired() {
        return required;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public String getDescription() {
        return description;
    }
}