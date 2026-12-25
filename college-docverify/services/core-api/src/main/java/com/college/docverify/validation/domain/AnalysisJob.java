package com.college.docverify.validation.domain;

import com.college.docverify.common.model.DocumentType;
import java.util.UUID;

/**
 * One analysis job for the AI service. The service is stateless: it fetches the file from
 * contentUrl with its service token and posts the result back to /internal/v1/analysis-results.
 */
public record AnalysisJob(UUID jobId, UUID applicationId, UUID documentId, DocumentType documentType,
        UUID versionId, int versionNo, String storageKey, String mime, String sha256, String contentUrl) {
}
