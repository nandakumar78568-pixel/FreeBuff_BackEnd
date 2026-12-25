package com.college.docverify.verification.infrastructure;

import com.college.docverify.verification.domain.DigiLockerGateway;
import com.college.docverify.verification.domain.ProviderRejectedException;
import com.college.docverify.verification.domain.ProviderUnavailableException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * HTTP client for the DigiLocker / API Setu requester API (OAuth 2.0, specification v1.12):
 * authorize page, token and refresh endpoint, issued-document list and file download.
 * 5xx, 429 and network errors throw ProviderUnavailableException (retried by ProviderCallGuard);
 * other 4xx answers throw ProviderRejectedException (no retry).
 */
@Component
class HttpDigiLockerGateway implements DigiLockerGateway {

    private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE =
            new ParameterizedTypeReference<>() {
            };

    private final VerificationProperties.DigiLocker properties;
    private final Clock clock;
    private final RestClient client;

    HttpDigiLockerGateway(VerificationProperties properties, Clock clock) {
        this.properties = properties.digilocker();
        this.clock = clock;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(this.properties.connectTimeoutMs());
        factory.setReadTimeout(this.properties.readTimeoutMs());
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    @Override
    public boolean configured() {
        return properties.configured();
    }

    @Override
    public String authorizeUrl(String state, String codeChallenge) {
        return UriComponentsBuilder.fromUriString(baseUrl() + "/public/oauth2/1/authorize")
                .queryParam("response_type", "code")
                .queryParam("client_id", properties.clientId())
                .queryParam("redirect_uri", properties.redirectUri())
                .queryParam("state", state)
                .queryParam("code_challenge", codeChallenge)
                .queryParam("code_challenge_method", "S256")
                .queryParam("purpose", "educational")
                .build()
                .encode()
                .toUriString();
    }

    @Override
    public LinkedToken exchange(String code, String codeVerifier) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("code", code);
        form.add("grant_type", "authorization_code");
        form.add("redirect_uri", properties.redirectUri());
        form.add("code_verifier", codeVerifier);
        return requestToken(form);
    }

    @Override
    public LinkedToken refresh(String refreshToken) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "refresh_token");
        form.add("refresh_token", refreshToken);
        return requestToken(form);
    }

    @Override
    public List<IssuedDocument> listIssued(String accessToken) {
        Map<String, Object> answer;
        try {
            answer = client.get()
                    .uri(baseUrl() + "/public/oauth2/2/files/issued")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .retrieve()
                    .body(MAP_TYPE);
        } catch (RestClientResponseException e) {
            rejectOrUnavailable("document list", e);
            return List.of();
        } catch (ResourceAccessException e) {
            throw new ProviderUnavailableException(networkError(e), 0);
        }
        if (answer == null || !(answer.get("items") instanceof List<?> items)) {
            return List.of();
        }
        List<IssuedDocument> documents = new ArrayList<>();
        for (Object item : items) {
            if (item instanceof Map<?, ?> map) {
                documents.add(new IssuedDocument(text(map.get("uri")), text(map.get("name")),
                        text(map.get("doctype")), text(map.get("issuer")), text(map.get("mime")),
                        text(map.get("date"))));
            }
        }
        return documents;
    }

    @Override
    public byte[] fetchFile(String accessToken, String uri) {
        try {
            byte[] body = client.get()
                    .uri(UriComponentsBuilder.fromUriString(baseUrl())
                            .path("/public/oauth2/1/file/{uri}")
                            .buildAndExpand(uri)
                            .encode()
                            .toUri())
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .retrieve()
                    .body(byte[].class);
            return body == null ? new byte[0] : body;
        } catch (RestClientResponseException e) {
            rejectOrUnavailable("file fetch", e);
            return new byte[0];
        } catch (ResourceAccessException e) {
            throw new ProviderUnavailableException(networkError(e), 0);
        }
    }

    private LinkedToken requestToken(MultiValueMap<String, String> form) {
        String basic = Base64.getEncoder().encodeToString(
                (properties.clientId() + ":" + properties.clientSecret()).getBytes(StandardCharsets.UTF_8));
        Map<String, Object> answer;
        try {
            answer = client.post()
                    .uri(baseUrl() + "/public/oauth2/1/token")
                    .header(HttpHeaders.AUTHORIZATION, "Basic " + basic)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(MAP_TYPE);
        } catch (RestClientResponseException e) {
            rejectOrUnavailable("token", e);
            return null;
        } catch (ResourceAccessException e) {
            throw new ProviderUnavailableException(networkError(e), 0);
        }
        if (answer == null || answer.get("access_token") == null) {
            throw new ProviderUnavailableException("DigiLocker token answer has no access_token", 0);
        }
        Instant now = clock.instant();
        long expiresIn = number(answer.get("expires_in"), 3600);
        Instant expiresAt = now.plusSeconds(expiresIn);
        Instant consentValidTill = answer.get("consent_valid_till") == null ? null
                : Instant.ofEpochSecond(number(answer.get("consent_valid_till"), 0));
        String refreshToken = text(answer.get("refresh_token"));
        return new LinkedToken(String.valueOf(answer.get("access_token")), refreshToken, expiresAt, consentValidTill);
    }

    private String baseUrl() {
        String base = properties.apiBaseUrl();
        return base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    private static void rejectOrUnavailable(String operation, RestClientResponseException e) {
        int code = e.getStatusCode().value();
        if (code >= 500 || code == 429) {
            throw new ProviderUnavailableException("DigiLocker HTTP " + code + " on " + operation, 0);
        }
        throw new ProviderRejectedException("DigiLocker rejected the " + operation + " request: HTTP " + code);
    }

    private static String networkError(ResourceAccessException e) {
        return "DigiLocker network error: "
                + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
    }

    private static String text(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static long number(Object value, long fallback) {
        if (value instanceof Number n) {
            return n.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (RuntimeException e) {
            return fallback;
        }
    }
}
