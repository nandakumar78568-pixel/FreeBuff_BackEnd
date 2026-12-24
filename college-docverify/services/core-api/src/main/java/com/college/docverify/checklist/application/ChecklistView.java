package com.college.docverify.checklist.application;

import com.college.docverify.checklist.domain.Checklist;
import com.college.docverify.common.model.DocumentType;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ChecklistView(UUID id, UUID categoryId, int version, LocalDate effectiveFrom, boolean active,
        List<Item> items) {

    public record Item(DocumentType documentType, boolean required, int sortOrder, String description) {
    }

    static ChecklistView from(Checklist c) {
        List<Item> items = c.getItems().stream()
                .map(i -> new Item(i.getDocumentType(), i.isRequired(), i.getSortOrder(), i.getDescription()))
                .toList();
        return new ChecklistView(c.getId(), c.getCategoryId(), c.getVersionNo(), c.getEffectiveFrom(), c.isActive(), items);
    }
}