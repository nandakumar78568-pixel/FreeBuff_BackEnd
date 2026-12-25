package com.college.docverify.validation.api;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.UUID;

/** Body of POST /internal/v1/analysis-results (AI service, service token only). */
public record AnalysisResultRequest(UUID jobId, UUID applicationId, UUID documentId, String detectedType,
        String documentStatus, @NotEmpty List<AnalysisFieldRequest> fields) {
}
