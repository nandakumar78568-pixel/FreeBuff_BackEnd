package com.college.docverify.documents.application;

import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.model.DocumentType;
import com.college.docverify.documents.domain.Document;
import com.college.docverify.documents.domain.DocumentRepository;
import com.college.docverify.documents.domain.DocumentStatus;
import com.college.docverify.documents.domain.DocumentStorage;
import com.college.docverify.documents.domain.DocumentVersion;
import com.college.docverify.documents.domain.ExtractedField;
import com.college.docverify.documents.domain.ExtractedFieldRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * What the validation module and the AI link may do with documents: read the current files,
 * store extracted fields returned by the AI service, and move the document status.
 */
@Service
public class DocumentAnalysis {

    private final DocumentRepository documents;
    private final ExtractedFieldRepository fields;
    private final DocumentStorage storage;
    private final Clock clock;

    public DocumentAnalysis(DocumentRepository documents, ExtractedFieldRepository fields, DocumentStorage storage,
            Clock clock) {
        this.documents = documents;
        this.fields = fields;
        this.storage = storage;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<DocumentSnapshot> documents(UUID applicationId) {
        List<DocumentSnapshot> result = new ArrayList<>();
        for (Document d : documents.findByApplication(applicationId)) {
            DocumentVersion version = documents.findVersion(d.getId(), d.getCurrentVersionNo()).orElse(null);
            result.add(new DocumentSnapshot(d.getId(), d.getApplicationId(), d.getDocumentType(), d.getStatus(),
                    version == null ? null : version.getId(),
                    d.getCurrentVersionNo(),
                    version == null ? null : version.getStorageKey(),
                    version == null ? null : version.getSha256(),
                    version == null ? null : version.getMime()));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public DocumentSnapshot document(UUID documentId) {
        Document d = documents.findById(documentId)
                .orElseThrow(() -> DocVerifyException.notFound("Document not found."));
        DocumentVersion version = documents.findVersion(d.getId(), d.getCurrentVersionNo()).orElse(null);
        return new DocumentSnapshot(d.getId(), d.getApplicationId(), d.getDocumentType(), d.getStatus(),
                version == null ? null : version.getId(), d.getCurrentVersionNo(),
                version == null ? null : version.getStorageKey(),
                version == null ? null : version.getSha256(),
                version == null ? null : version.getMime());
    }

    @Transactional(readOnly = true)
    public List<ExtractedFieldView> extractedFields(UUID applicationId) {
        Map<UUID, DocumentType> types = new LinkedHashMap<>();
        List<ExtractedFieldView> result = new ArrayList<>();
        for (Document d : documents.findByApplication(applicationId)) {
            types.put(d.getId(), d.getDocumentType());
        }
        for (Map.Entry<UUID, DocumentType> entry : types.entrySet()) {
            for (ExtractedField f : fields.findByDocument(entry.getKey())) {
                result.add(new ExtractedFieldView(f.getDocumentId(), entry.getValue(), f.getVersionId(),
                        f.getField(), f.getValue(), f.getConfidence(), f.getPage(), box(f)));
            }
        }
        return result;
    }

    /** Replaces the extracted fields of a document with the latest AI result for that document. */
    @Transactional
    public int replaceExtracted(UUID documentId, UUID versionId, List<ExtractedValue> values) {
        fields.deleteByDocument(documentId);
        Instant now = clock.instant();
        List<ExtractedField> rows = new ArrayList<>();
        for (ExtractedValue v : values) {
            List<Integer> box = v.box() == null || v.box().size() != 4 ? null : v.box();
            rows.add(ExtractedField.of(documentId, versionId, v.field(), v.value(), v.confidence(), v.page(),
                    box == null ? null : box.get(0), box == null ? null : box.get(1),
                    box == null ? null : box.get(2), box == null ? null : box.get(3), now));
        }
        fields.saveAll(rows);
        return rows.size();
    }

    @Transactional
    public void updateStatus(UUID documentId, String statusName) {
        DocumentStatus status;
        try {
            status = DocumentStatus.valueOf(statusName);
        } catch (IllegalArgumentException e) {
            throw DocVerifyException.badRequest("invalid-document-status", "Invalid document status",
                    "Use one of the six verification statuses.");
        }
        Document document = documents.findById(documentId)
                .orElseThrow(() -> DocVerifyException.notFound("Document not found."));
        document.changeStatus(status, clock.instant());
        documents.save(document);
    }

    /** Bytes of the current version, for the AI service (service token only). */
    @Transactional(readOnly = true)
    public DocumentContent contentForService(UUID documentId, Integer versionNo) {
        Document document = documents.findById(documentId)
                .orElseThrow(() -> DocVerifyException.notFound("Document not found."));
        int number = versionNo == null ? document.getCurrentVersionNo() : versionNo;
        DocumentVersion version = documents.findVersion(documentId, number)
                .orElseThrow(() -> DocVerifyException.notFound("Document version not found."));
        return new DocumentContent(storage.get(version.getStorageKey()), version.getMime());
    }

    /** True when a file with this sha256 is stored in a document of another application (exact duplicate). */
    @Transactional(readOnly = true)
    public boolean isDuplicateFileOutsideApplication(String sha256, UUID applicationId) {
        return documents.isShaInOtherApplication(sha256, applicationId);
    }

    /** True when another application holds an extracted field with the same name and value. */
    @Transactional(readOnly = true)
    public boolean isFieldValueOutsideApplication(String field, String value, UUID applicationId) {
        return fields.countByFieldAndValueOutsideApplication(field, value, applicationId) > 0;
    }

    private static List<Integer> box(ExtractedField f) {
        if (f.getBoxX() == null || f.getBoxY() == null || f.getBoxW() == null || f.getBoxH() == null) {
            return null;
        }
        return List.of(f.getBoxX(), f.getBoxY(), f.getBoxW(), f.getBoxH());
    }
}
