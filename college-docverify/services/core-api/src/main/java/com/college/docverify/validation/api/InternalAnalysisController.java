package com.college.docverify.validation.api;

import com.college.docverify.documents.application.DocumentAnalysis;
import com.college.docverify.documents.application.DocumentContent;
import com.college.docverify.documents.application.ExtractedValue;
import com.college.docverify.validation.application.AnalysisAccepted;
import com.college.docverify.validation.application.AnalysisResultInput;
import com.college.docverify.validation.application.RecordAnalysisResult;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Internal contract between the Core API and the AI service. Service token only (role SERVICE),
 * never reachable with a user token (see SecurityConfig: /internal/** hasRole('SERVICE')).
 */
@RestController
@RequestMapping("/internal/v1")
public class InternalAnalysisController {

    private final RecordAnalysisResult recordAnalysisResult;
    private final DocumentAnalysis documents;

    public InternalAnalysisController(RecordAnalysisResult recordAnalysisResult, DocumentAnalysis documents) {
        this.recordAnalysisResult = recordAnalysisResult;
        this.documents = documents;
    }

    /** The AI service posts OCR fields and flags here after it processes a job. */
    @PostMapping("/analysis-results")
    @PreAuthorize("hasRole('SERVICE')")
    public AnalysisAccepted analysisResult(@Valid @RequestBody AnalysisResultRequest body) {
        List<ExtractedValue> fields = body.fields() == null ? List.of() : body.fields().stream()
                .map(f -> new ExtractedValue(f.field(), f.value(), f.confidence(), f.page(), f.box()))
                .toList();
        return recordAnalysisResult.execute(new AnalysisResultInput(body.jobId(), body.applicationId(),
                body.documentId(), body.detectedType(), body.documentStatus(), fields));
    }

    /** The AI service reads the file bytes here with its service token. No user audit row is written. */
    @GetMapping("/documents/{documentId}/content")
    @PreAuthorize("hasRole('SERVICE')")
    public ResponseEntity<byte[]> documentContent(@PathVariable UUID documentId,
            @RequestParam(required = false) Integer version) {
        DocumentContent content = documents.contentForService(documentId, version);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.mime()))
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header("X-Content-Type-Options", "nosniff")
                .body(content.bytes());
    }
}
