package com.college.docverify.verification.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.college.docverify.verification.domain.DigiLockerGateway;
import com.college.docverify.verification.domain.ProviderRejectedException;
import com.college.docverify.verification.domain.ProviderUnavailableException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Runs HttpDigiLockerGateway against a local HTTP server that imitates the API Setu endpoints. */
class HttpDigiLockerGatewayTest {

    private static final Instant NOW = Instant.parse("2026-12-25T10:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final byte[] PDF = "%PDF-1.4 issued".getBytes(StandardCharsets.UTF_8);

    private HttpServer server;
    private final AtomicReference<String> lastTokenRequest = new AtomicReference<>();
    private final AtomicReference<String> lastTokenAuth = new AtomicReference<>();
    private final AtomicReference<String> lastBearer = new AtomicReference<>();
    private final AtomicInteger issuedStatus = new AtomicInteger(200);

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/public/oauth2/1/token", exchange -> {
            lastTokenAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            String form = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            lastTokenRequest.set(form);
            if (form.contains("code=expired")) {
                respond(exchange, 400, "application/json", "{\"error\":\"invalid_grant\"}".getBytes(StandardCharsets.UTF_8));
                return;
            }
            respond(exchange, 200, "application/json", """
                    {"access_token":"at-1","refresh_token":"rt-1","expires_in":3600,
                     "consent_valid_till":1790000000,"token_type":"Bearer"}
                    """.getBytes(StandardCharsets.UTF_8));
        });
        server.createContext("/public/oauth2/2/files/issued", exchange -> {
            lastBearer.set(exchange.getRequestHeaders().getFirst("Authorization"));
            respond(exchange, issuedStatus.get(), "application/json", """
                    {"items":[{"uri":"in.gov.cbse-ABC123","name":"Class XII Marksheet","doctype":"MARKSHEET",
                     "issuer":"CBSE","mime":"application/pdf","date":"2024-05-01T00:00:00Z"}]}
                    """.getBytes(StandardCharsets.UTF_8));
        });
        server.createContext("/public/oauth2/1/file/", exchange -> {
            lastBearer.set(exchange.getRequestHeaders().getFirst("Authorization"));
            if (exchange.getRequestURI().getPath().contains("missing")) {
                respond(exchange, 404, "application/json", "{}".getBytes(StandardCharsets.UTF_8));
                return;
            }
            respond(exchange, 200, "application/pdf", PDF);
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private HttpDigiLockerGateway gateway() {
        String base = "http://127.0.0.1:" + server.getAddress().getPort();
        VerificationProperties properties = new VerificationProperties(
                new VerificationProperties.DigiLocker(base, "client-id-1", "client-secret-1",
                        "https://college.example/api/v1/digilocker/callback", 2000, 4000),
                new VerificationProperties.Qr("x"), new VerificationProperties.Retry(1, 0),
                new VerificationProperties.Circuit(1, 1));
        return new HttpDigiLockerGateway(properties, CLOCK);
    }

    private static void respond(HttpExchange exchange, int status, String type, byte[] body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", type);
        exchange.sendResponseHeaders(status, body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }

    @Test
    void authorizeUrlCarriesOauthParameters() {
        String url = gateway().authorizeUrl("state-1", "challenge-1");
        assertThat(url).startsWith("http://127.0.0.1:");
        assertThat(url).contains("/public/oauth2/1/authorize")
                .contains("response_type=code")
                .contains("client_id=client-id-1")
                .contains("state=state-1")
                .contains("code_challenge=challenge-1")
                .contains("code_challenge_method=S256");
        assertThat(java.net.URLDecoder.decode(url, StandardCharsets.UTF_8))
                .contains("redirect_uri=https://college.example/api/v1/digilocker/callback");
    }

    @Test
    void exchangeSendsBasicAuthAndFormAndParsesTokens() {
        HttpDigiLockerGateway gateway = gateway();
        assertThat(gateway.configured()).isTrue();
        DigiLockerGateway.LinkedToken token = gateway.exchange("code-1", "verifier-1");

        assertThat(token.accessToken()).isEqualTo("at-1");
        assertThat(token.refreshToken()).isEqualTo("rt-1");
        assertThat(token.expiresAt()).isEqualTo(NOW.plusSeconds(3600));
        assertThat(token.consentValidTill()).isEqualTo(Instant.ofEpochSecond(1790000000));
        String expectedBasic = "Basic " + Base64.getEncoder().encodeToString(
                "client-id-1:client-secret-1".getBytes(StandardCharsets.UTF_8));
        assertThat(lastTokenAuth.get()).isEqualTo(expectedBasic);
        assertThat(lastTokenRequest.get()).contains("code=code-1")
                .contains("grant_type=authorization_code")
                .contains("code_verifier=verifier-1")
                .contains("redirect_uri=https%3A%2F%2Fcollege.example");
    }

    @Test
    void refreshAndRejectedTokenAnswer() {
        HttpDigiLockerGateway gateway = gateway();
        assertThat(gateway.refresh("rt-1").accessToken()).isEqualTo("at-1");
        assertThat(lastTokenRequest.get()).contains("grant_type=refresh_token").contains("refresh_token=rt-1");

        // A 4xx token answer is a rejection (no retry, no circuit trip).
        assertThatThrownBy(() -> gateway.exchange("expired", "verifier-1"))
                .isInstanceOf(ProviderRejectedException.class)
                .hasMessageContaining("token").hasMessageContaining("400");
    }

    @Test
    void listIssuedAndFetchFileUseBearerToken() {
        HttpDigiLockerGateway gateway = gateway();
        List<DigiLockerGateway.IssuedDocument> issued = gateway.listIssued("at-1");
        assertThat(lastBearer.get()).isEqualTo("Bearer at-1");
        assertThat(issued).containsExactly(new DigiLockerGateway.IssuedDocument("in.gov.cbse-ABC123",
                "Class XII Marksheet", "MARKSHEET", "CBSE", "application/pdf", "2024-05-01T00:00:00Z"));

        assertThat(gateway.fetchFile("at-1", "in.gov.cbse-ABC123")).isEqualTo(PDF);

        assertThatThrownBy(() -> gateway.fetchFile("at-1", "missing-uri"))
                .isInstanceOf(ProviderRejectedException.class)
                .hasMessageContaining("404");
        issuedStatus.set(503);
        assertThatThrownBy(() -> gateway.listIssued("at-1"))
                .isInstanceOf(ProviderUnavailableException.class)
                .hasMessageContaining("503");
    }
}
