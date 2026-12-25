package com.college.docverify.validation.application;

import com.college.docverify.documents.application.ExtractedValue;
import java.util.List;
import java.util.UUID;

/** One analysis result posted by the AI service to POST /internal/v1/analysis-results. */
public record AnalysisResultInput(UUID jobId, UUID applicationId, UUID documentId, String detectedType,
        String documentStatus, List<ExtractedValue> fields) {
}
