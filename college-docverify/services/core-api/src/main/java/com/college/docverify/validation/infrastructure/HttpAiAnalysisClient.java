package com.college.docverify.validation.infrastructure;

import com.college.docverify.validation.domain.AiAnalysisClient;
import com.college.docverify.validation.domain.AnalysisJob;
import com.college.docverify.validation.domain.AnalysisJobResult;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * HTTP adapter for POST {ai.base-url}/internal/v1/analysis-jobs. It has a connect and read timeout
 * and converts every failure to a rejected result, so a down AI service never blocks an upload or a run.
 */
@Component
public class HttpAiAnalysisClient implements AiAnalysisClient {

    private static final Logger log = LoggerFactory.getLogger(HttpAiAnalysisClient.class);

    private final AiProperties properties;
    private final RestClient client;

    public HttpAiAnalysisClient(AiProperties properties) {
        this.properties = properties;
        this.client = buildClient(properties);
    }

    @Override
    public AnalysisJobResult submitAnalysis(AnalysisJob job) {
        if (properties.baseUrl() == null || properties.baseUrl().isBlank()) {
            return AnalysisJobResult.rejected("AI service base URL is not configured (docverify.ai.base-url).");
        }
        try {
            client.post()
                    .uri("/internal/v1/analysis-jobs")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(AnalysisJobRequest.from(job, properties.coreBaseUrl()))
                    .retrieve()
                    .toBodilessEntity();
            return AnalysisJobResult.accepted(job.jobId().toString());
        } catch (RuntimeException e) {
            log.warn("AI service did not accept job {} for document {}: {}", job.jobId(), job.documentId(),
                    e.getMessage());
            return AnalysisJobResult.rejected("AI service unavailable: " + e.getMessage());
        }
    }

    private static RestClient buildClient(AiProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.connectTimeoutMs());
        factory.setReadTimeout(properties.readTimeoutMs());
        RestClient.Builder builder = RestClient.builder().requestFactory(factory);
        if (properties.baseUrl() != null && !properties.baseUrl().isBlank()) {
            builder.baseUrl(properties.baseUrl());
        }
        if (properties.serviceToken() != null && !properties.serviceToken().isBlank()) {
            builder.defaultHeader("Authorization", "Bearer " + properties.serviceToken());
        }
        return builder.build();
    }

    /** Body of POST /internal/v1/analysis-jobs on the AI service. */
    record AnalysisJobRequest(UUID jobId, UUID applicationId, UUID documentId, String documentType, UUID versionId,
            int versionNo, String storageKey, String mime, String sha256, String contentUrl) {

        static AnalysisJobRequest from(AnalysisJob job, String coreBaseUrl) {
            String url = stripTrailingSlash(coreBaseUrl) + "/internal/v1/documents/" + job.documentId()
                    + "/content?version=" + job.versionNo();
            return new AnalysisJobRequest(job.jobId(), job.applicationId(), job.documentId(),
                    job.documentType().name(), job.versionId(), job.versionNo(), job.storageKey(), job.mime(),
                    job.sha256(), url);
        }

        private static String stripTrailingSlash(String url) {
            return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
        }
    }
}
