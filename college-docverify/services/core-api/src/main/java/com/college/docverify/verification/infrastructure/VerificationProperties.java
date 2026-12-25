package com.college.docverify.verification.infrastructure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** docverify.verification: DigiLocker, QR secret, retry and circuit breaker settings. */
@ConfigurationProperties(prefix = "docverify.verification")
public record VerificationProperties(DigiLocker digilocker, Qr qr, Retry retry, Circuit circuit) {

    /**
     * DigiLocker / API Setu requester OAuth settings. apiBaseUrl defaults to the DigiLocker
     * production host; set it only for a host that API Setu assigns to your client.
     */
    public record DigiLocker(String apiBaseUrl, String clientId, String clientSecret, String redirectUri,
            int connectTimeoutMs, int readTimeoutMs) {

        public static final String PRODUCTION_BASE_URL = "https://api.digitallocker.gov.in";

        public DigiLocker {
            if (apiBaseUrl == null || apiBaseUrl.isBlank()) {
                apiBaseUrl = PRODUCTION_BASE_URL;
            }
            if (clientId == null) {
                clientId = "";
            }
            if (clientSecret == null) {
                clientSecret = "";
            }
            if (redirectUri == null) {
                redirectUri = "";
            }
            if (connectTimeoutMs <= 0) {
                connectTimeoutMs = 2000;
            }
            if (readTimeoutMs <= 0) {
                readTimeoutMs = 4000;
            }
        }

        /** True when client id, client secret and redirect URI are all set. */
        public boolean configured() {
            return !clientId.isBlank() && !clientSecret.isBlank() && !redirectUri.isBlank();
        }
    }

    public record Qr(String secret) {

        public Qr {
            if (secret == null) {
                secret = "";
            }
        }
    }

    public record Retry(int maxAttempts, long backoffMs) {

        public Retry {
            if (maxAttempts <= 0) {
                maxAttempts = 3;
            }
            if (backoffMs < 0) {
                backoffMs = 200;
            }
        }
    }

    public record Circuit(int failureThreshold, long openSeconds) {

        public Circuit {
            if (failureThreshold <= 0) {
                failureThreshold = 3;
            }
            if (openSeconds <= 0) {
                openSeconds = 30;
            }
        }
    }

    public VerificationProperties {
        if (digilocker == null) {
            digilocker = new DigiLocker("", "", "", "", 0, 0);
        }
        if (qr == null) {
            qr = new Qr(null);
        }
        if (retry == null) {
            retry = new Retry(0, 0);
        }
        if (circuit == null) {
            circuit = new Circuit(0, 0);
        }
    }
}
