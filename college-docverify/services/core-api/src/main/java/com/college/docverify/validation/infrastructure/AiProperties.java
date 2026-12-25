package com.college.docverify.validation.infrastructure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * How the Core API reaches the AI service (architecture section 3: slow work is asynchronous,
 * the AI service is stateless and only gets a service token).
 */
@ConfigurationProperties(prefix = "docverify.ai")
public record AiProperties(String baseUrl, String serviceToken, String coreBaseUrl, int connectTimeoutMs,
        int readTimeoutMs) {

    public AiProperties {
        if (coreBaseUrl == null || coreBaseUrl.isBlank()) {
            coreBaseUrl = "http://localhost:8080";
        }
        if (connectTimeoutMs <= 0) {
            connectTimeoutMs = 2000;
        }
        if (readTimeoutMs <= 0) {
            readTimeoutMs = 5000;
        }
    }
}
