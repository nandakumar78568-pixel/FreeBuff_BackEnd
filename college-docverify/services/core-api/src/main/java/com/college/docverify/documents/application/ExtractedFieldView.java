package com.college.docverify.documents.application;

import com.college.docverify.common.model.DocumentType;
import java.util.List;
import java.util.UUID;

/** A field read from a document, with its position on the page for evidence highlights. */
public record ExtractedFieldView(UUID documentId, DocumentType documentType, UUID versionId, String field, String value,
        Double confidence, Integer page, List<Integer> box) {
}
