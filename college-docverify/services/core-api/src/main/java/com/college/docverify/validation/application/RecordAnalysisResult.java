package com.college.docverify.validation.application;

import com.college.docverify.admission.application.ApplicationWorkflow;
import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.model.DocumentType;
import com.college.docverify.documents.application.DocumentAnalysis;
import com.college.docverify.documents.application.DocumentSnapshot;
import com.college.docverify.documents.application.ExtractedValue;
import com.college.docverify.findings.application.FindingCategory;
import com.college.docverify.findings.application.FindingDraft;
import com.college.docverify.findings.application.FindingEvidence;
import com.college.docverify.findings.application.FindingRecorder;
import com.college.docverify.findings.application.FindingSeverity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Receives an analysis result from the AI service: stores the extracted fields, updates the
 * document status, raises advisory findings (classification mismatch, tamper signs, duplicates,
 * photo check), then runs the rules again.
 */
@Service
public class RecordAnalysisResult {

    private final DocumentAnalysis documents;
    private final FindingRecorder findings;
    private final RunValidation runValidation;
    private final ApplicationWorkflow workflow;
    private final AuditRecorder audit;

    public RecordAnalysisResult(DocumentAnalysis documents, FindingRecorder findings, RunValidation runValidation,
            ApplicationWorkflow workflow, AuditRecorder audit) {
        this.documents = documents;
        this.findings = findings;
        this.runValidation = runValidation;
        this.workflow = workflow;
        this.audit = audit;
    }

    @Transactional
    public AnalysisAccepted execute(AnalysisResultInput input) {
        if (input.documentId() == null) {
            throw DocVerifyException.badRequest("document-required", "Document required",
                    "The analysis result must name the documentId.");
        }
        DocumentSnapshot document = documents.document(input.documentId());
        if (input.applicationId() != null && !input.applicationId().equals(document.applicationId())) {
            throw DocVerifyException.badRequest("application-mismatch", "Application mismatch",
                    "The document does not belong to the given applicationId.");
        }
        if (input.documentStatus() != null && !input.documentStatus().isBlank()) {
            documents.updateStatus(document.documentId(), input.documentStatus());
        }
        List<ExtractedValue> fields = input.fields() == null ? List.of() : input.fields();
        int stored = document.versionId() == null ? 0
                : documents.replaceExtracted(document.documentId(), document.versionId(), fields);

        List<FindingDraft> drafts = new ArrayList<>();
        if (input.detectedType() != null && !input.detectedType().isBlank()) {
            DocumentType detected;
            try {
                detected = DocumentType.valueOf(input.detectedType());
            } catch (IllegalArgumentException e) {
                detected = null;
            }
            if (detected != null && detected != document.type()) {
                drafts.add(new FindingDraft(document.documentId(), FindingCategory.DOCUMENT_TYPE_MISMATCH,
                        FindingSeverity.HIGH,
                        "Document was uploaded as " + document.type() + " but looks like " + detected + ".",
                        List.of()));
            }
        }
        Map<String, String> markers = markerMap(fields);
        raiseMarkerFindings(document, markers, drafts);
        if (!drafts.isEmpty()) {
            findings.raiseAll(document.applicationId(), null, drafts);
        }
        audit.record(null, "ANALYSIS_RESULT_RECEIVED", "DOCUMENT", document.documentId(),
                "job=" + input.jobId() + " fields=" + stored + " status=" + document.status());

        ValidationRunView run = runValidation.executeForSystem(document.applicationId());
        // The first analysis result moves the case from PROCESSING to UNDER_REVIEW for a human decision.
        workflow.beginReview(document.applicationId());
        return new AnalysisAccepted(document.documentId(), stored, run.id());
    }

    private static Map<String, String> markerMap(List<ExtractedValue> fields) {
        Map<String, String> markers = new LinkedHashMap<>();
        for (ExtractedValue v : fields) {
            if (v.field() != null) {
                markers.put(v.field(), v.value() == null ? "" : v.value().trim());
            }
        }
        return markers;
    }

    /** Turns the AI check fields into advisory findings. Reasons are stable so a re-run does not add copies. */
    private void raiseMarkerFindings(DocumentSnapshot document, Map<String, String> markers,
            List<FindingDraft> drafts) {
        String tamper = markers.get("tamperSuspected");
        if ("true".equalsIgnoreCase(tamper)) {
            String score = markers.getOrDefault("tamperScore", "");
            String detail = markers.getOrDefault("tamperDetail", "");
            drafts.add(new FindingDraft(document.documentId(), FindingCategory.TAMPER_SUSPECTED, FindingSeverity.HIGH,
                    "The AI check found signs of tampering in this document.",
                    List.of(new FindingEvidence(document.documentId(), "tamperSuspected", "true", null, null, null),
                            new FindingEvidence(document.documentId(), "tamperScore", score, null, null, null),
                            new FindingEvidence(document.documentId(), "tamperDetail",
                                    detail.length() > 300 ? detail.substring(0, 300) : detail, null, null, null))));
        }
        if (document.sha256() != null && !document.sha256().isBlank()
                && documents.isDuplicateFileOutsideApplication(document.sha256(), document.applicationId())) {
            drafts.add(new FindingDraft(document.documentId(), FindingCategory.DUPLICATE_DOCUMENT, FindingSeverity.HIGH,
                    "The same file is already used in another application.",
                    List.of(new FindingEvidence(document.documentId(), "sha256", document.sha256(), null, null,
                            null))));
        }
        String perceptualHash = markers.get("perceptualHash");
        if (perceptualHash != null && !perceptualHash.isBlank()
                && documents.isFieldValueOutsideApplication("perceptualHash", perceptualHash,
                        document.applicationId())) {
            drafts.add(new FindingDraft(document.documentId(), FindingCategory.DUPLICATE_DOCUMENT,
                    FindingSeverity.MEDIUM, "The document looks like a document in another application.",
                    List.of(new FindingEvidence(document.documentId(), "perceptualHash", perceptualHash, null, null,
                            null))));
        }
        String photoCheck = markers.get("photoCheck");
        if ("FAIL".equalsIgnoreCase(photoCheck)) {
            String reason = markers.getOrDefault("photoCheckReason", "");
            drafts.add(new FindingDraft(document.documentId(), FindingCategory.PHOTO_CHECK, FindingSeverity.MEDIUM,
                    "The photo check failed.",
                    List.of(new FindingEvidence(document.documentId(), "photoCheck", "FAIL", null, null, null),
                            new FindingEvidence(document.documentId(), "photoCheckReason", reason, null, null,
                                    null))));
        }
    }
}
