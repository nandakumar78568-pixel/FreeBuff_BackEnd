package com.college.docverify.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.college.docverify.common.security.JwtTokenService;
import com.college.docverify.common.security.Role;
import com.college.docverify.identity.domain.ContactIdentifier;
import com.college.docverify.identity.domain.User;
import com.college.docverify.identity.domain.UserRepository;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * End-to-end test against a real PostgreSQL database (Testcontainers, free and open source).
 * Covers: AI marker findings (tamper, duplicate, photo), dashboard, approval certificate,
 * public certificate check and short-lived signed document links.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class CoreApiIntegrationTest {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18");

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) throws Exception {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("docverify.ai.base-url", () -> "");
        String storageDir = Files.createTempDirectory("docverify-it-").toString();
        registry.add("docverify.storage.local-dir", () -> storageDir);
        registry.add("docverify.notification.outbox-initial-delay-ms", () -> "600000");
        registry.add("docverify.notification.outbox-poll-interval-ms", () -> "600000");
    }

    @LocalServerPort
    int port;

    @Autowired
    UserRepository users;

    @Autowired
    JwtTokenService tokens;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void fullFlowFromUploadToApprovalCertificateAndSignedLink() throws Exception {
        String base = "http://localhost:" + port;
        String officerToken = staffToken("officer@college.test");
        String applicant = createApplicant();
        String applicantToken = tokens.issue(UUID.fromString(applicant), Role.APPLICANT).accessToken();
        String serviceToken = tokens.issueService().accessToken();

        HttpResponse<String> consent = postJson(base, "/api/v1/consents", applicantToken,
                Map.of("purpose", "ADMISSION_PROCESSING"));
        assertThat(consent.statusCode()).as("consent: %s", consent.body()).isEqualTo(201);

        UUID ugCategory = ugCategoryId(base, officerToken);

        // --- application 1: Asha Kumari ---
        App app = startAndFill(base, applicantToken, ugCategory, 2026, "Asha Kumari");
        byte[] marksheet = pdf("Marksheet of Asha Kumari");
        UUID marksheetDoc = upload(base, applicantToken, app.id, "TWELFTH_MARKSHEET", "marksheet.pdf", "application/pdf",
                marksheet);
        upload(base, applicantToken, app.id, "TRANSFER_CERTIFICATE", "tc.pdf", "application/pdf",
                pdf("Transfer certificate Asha Kumari"));
        upload(base, applicantToken, app.id, "COMMUNITY_CERTIFICATE", "community.pdf", "application/pdf",
                pdf("Community certificate Asha Kumari"));
        upload(base, applicantToken, app.id, "ID_PROOF", "id.pdf", "application/pdf", pdf("ID proof Asha Kumari"));
        UUID photoDoc = upload(base, applicantToken, app.id, "PHOTO", "photo.png", "image/png", png("photo Asha"));
        upload(base, applicantToken, app.id, "SIGNATURE", "sign.png", "image/png", png("signature Asha"));
        submit(base, applicantToken, app.id);

        // AI result for the marksheet: classification ok, no tamper.
        Map<String, Object> marksheetResult = result(app.id, marksheetDoc, "TWELFTH_MARKSHEET", List.of(
                field("studentName", "Asha Kumari"),
                field("tamperSuspected", "false"),
                field("perceptualHash", "abcdef0123456789")));
        assertThat(postJson(base, "/internal/v1/analysis-results", serviceToken, marksheetResult).statusCode())
                .isEqualTo(200);

        // AI result for the photo: tamper signs + failed photo check.
        Map<String, Object> photoResult = result(app.id, photoDoc, "PHOTO", List.of(
                field("photoCheck", "FAIL"),
                field("photoCheckReason", "no face found in the photo"),
                field("tamperSuspected", "true"),
                field("tamperScore", "0.420"),
                field("tamperDetail", "editor metadata: photoshop")));
        assertThat(postJson(base, "/internal/v1/analysis-results", serviceToken, photoResult).statusCode())
                .isEqualTo(200);

        JsonNode appAfterAnalysis = getJson(base, "/api/v1/applications/" + app.id, applicantToken);
        assertThat(appAfterAnalysis.get("status").asString()).isEqualTo("UNDER_REVIEW");

        JsonNode app1Findings = getJson(base, "/api/v1/applications/" + app.id + "/findings", officerToken);
        assertThat(categories(app1Findings)).contains("TAMPER_SUSPECTED", "PHOTO_CHECK");
        assertThat(severityOf(app1Findings, "TAMPER_SUSPECTED")).isEqualTo("HIGH");
        assertThat(severityOf(app1Findings, "PHOTO_CHECK")).isEqualTo("MEDIUM");

        // Download link (local storage -> signed public URL) returns the exact bytes.
        HttpResponse<String> linkResponse = postJson(base, "/api/v1/documents/" + marksheetDoc + "/download-links",
                applicantToken, null);
        assertThat(linkResponse.statusCode()).isEqualTo(201);
        JsonNode link = JSON.readTree(linkResponse.body());
        assertThat(link.get("storage").asString()).isEqualTo("signed");
        String url = link.get("url").asString();
        assertThat(url).startsWith("/api/v1/public/documents/" + marksheetDoc + "/content?");
        HttpResponse<byte[]> download = http.send(
                HttpRequest.newBuilder(URI.create(base + url)).GET().build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertThat(download.statusCode()).isEqualTo(200);
        assertThat(download.body()).isEqualTo(marksheet);
        HttpResponse<String> badLink = http.send(
                HttpRequest.newBuilder(URI.create(base + url.replaceAll("signature=.*", "signature=bad"))).GET()
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(badLink.statusCode()).isEqualTo(403);

        // --- application 2: same applicant, same marksheet file (duplicate) ---
        App app2 = startAndFill(base, applicantToken, ugCategory, 2027, "Asha Kumari");
        UUID marksheetDoc2 = upload(base, applicantToken, app2.id, "TWELFTH_MARKSHEET", "marksheet.pdf",
                "application/pdf", marksheet);
        upload(base, applicantToken, app2.id, "TRANSFER_CERTIFICATE", "tc.pdf", "application/pdf",
                pdf("Transfer certificate second"));
        upload(base, applicantToken, app2.id, "COMMUNITY_CERTIFICATE", "community.pdf", "application/pdf",
                pdf("Community certificate second"));
        upload(base, applicantToken, app2.id, "ID_PROOF", "id.pdf", "application/pdf", pdf("ID proof second"));
        upload(base, applicantToken, app2.id, "PHOTO", "photo.png", "image/png", png("photo second"));
        upload(base, applicantToken, app2.id, "SIGNATURE", "sign.png", "image/png", png("signature second"));
        submit(base, applicantToken, app2.id);
        assertThat(postJson(base, "/internal/v1/analysis-results", serviceToken,
                result(app2.id, marksheetDoc2, "TWELFTH_MARKSHEET", List.of(
                        field("studentName", "Asha Kumari"),
                        field("tamperSuspected", "false"),
                        field("perceptualHash", "abcdef0123456789")))).statusCode()).isEqualTo(200);
        JsonNode app2Findings = getJson(base, "/api/v1/applications/" + app2.id + "/findings", officerToken);
        List<String> duplicateSeverities = severitiesOf(app2Findings, "DUPLICATE_DOCUMENT");
        assertThat(duplicateSeverities).contains("HIGH", "MEDIUM");

        // --- approve application 1, certificate and public check ---
        HttpResponse<String> decision = postJson(base, "/api/v1/applications/" + app.id + "/decisions",
                officerToken, Map.of("outcome", "APPROVE", "reason", "All documents are in order."));
        assertThat(decision.statusCode()).isEqualTo(201);

        HttpResponse<String> certificateResponse = http.send(
                HttpRequest.newBuilder(URI.create(base + "/api/v1/applications/" + app.id + "/certificate"))
                        .header("Authorization", "Bearer " + applicantToken).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(certificateResponse.statusCode()).isEqualTo(200);
        String code = JSON.readTree(certificateResponse.body()).get("code").asString();
        assertThat(code).startsWith("DVC-").hasSize(20);

        HttpResponse<String> publicCheck = http.send(
                HttpRequest.newBuilder(URI.create(base + "/api/v1/public/certificates/" + code)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(publicCheck.statusCode()).isEqualTo(200);
        JsonNode publicView = JSON.readTree(publicCheck.body());
        assertThat(publicView.get("status").asString()).isEqualTo("VALID");
        assertThat(publicView.get("holderName").asString()).isEqualTo("Asha K.");
        assertThat(publicView.has("dateOfBirth")).isFalse();
        assertThat(publicView.get("categoryCode").asString()).isEqualTo("UG");

        HttpResponse<String> unknown = http.send(
                HttpRequest.newBuilder(URI.create(base + "/api/v1/public/certificates/DVC-0000000000000000"))
                        .GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(unknown.statusCode()).isEqualTo(404);

        // --- dashboard ---
        HttpResponse<String> dashboard = http.send(
                HttpRequest.newBuilder(URI.create(base + "/api/v1/dashboard/summary"))
                        .header("Authorization", "Bearer " + officerToken).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(dashboard.statusCode()).isEqualTo(200);
        JsonNode summary = JSON.readTree(dashboard.body());
        assertThat(summary.get("totalApplications").longValue()).isGreaterThanOrEqualTo(2L);
        assertThat(summary.get("applicationsByStatus").get("APPROVED").longValue()).isGreaterThanOrEqualTo(1L);
        assertThat(summary.get("openFindings").longValue()).isGreaterThanOrEqualTo(1L);
        assertThat(summary.has("openFindingsBySeverity")).isTrue();
        assertThat(summary.has("manualVerificationQueue")).isTrue();

        HttpResponse<String> applicantDashboard = http.send(
                HttpRequest.newBuilder(URI.create(base + "/api/v1/dashboard/summary"))
                        .header("Authorization", "Bearer " + applicantToken).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(applicantDashboard.statusCode()).isEqualTo(403);
    }

    private record App(UUID id) {
    }

    private String createApplicant() {
        User user = users.save(User.applicant(
                ContactIdentifier.parse("it-applicant-" + UUID.randomUUID() + "@test.example"), Instant.now()));
        return user.getId().toString();
    }

    private String staffToken(String email) throws Exception {
        HttpResponse<String> response = postJson("http://localhost:" + port, "/api/v1/auth/session", null,
                Map.of("email", email, "password", "Dev@12345"));
        assertThat(response.statusCode()).isEqualTo(201);
        return JSON.readTree(response.body()).get("accessToken").asString();
    }

    private UUID ugCategoryId(String base, String token) throws Exception {
        HttpResponse<String> response = http.send(
                HttpRequest.newBuilder(URI.create(base + "/api/v1/admission-categories"))
                        .header("Authorization", "Bearer " + token).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        JsonNode categories = JSON.readTree(response.body());
        for (int i = 0; i < categories.size(); i++) {
            JsonNode category = categories.get(i);
            if ("UG".equals(category.get("code").asString())) {
                return UUID.fromString(category.get("id").asString());
            }
        }
        throw new IllegalStateException("UG category is not seeded");
    }

    private App startAndFill(String base, String token, UUID categoryId, int year, String applicantName)
            throws Exception {
        HttpResponse<String> created = postJson(base, "/api/v1/applications", token,
                Map.of("categoryId", categoryId.toString(), "year", year));
        assertThat(created.statusCode()).as("POST /applications: %s", created.body()).isEqualTo(201);
        UUID id = UUID.fromString(JSON.readTree(created.body()).get("id").asString());
        HttpResponse<String> patched = sendJson(base, "PATCH", "/api/v1/applications/" + id, token,
                Map.of("applicantName", applicantName, "dateOfBirth", "2005-04-12", "parentName", "Ravi Kumar"),
                "If-Match", created.headers().firstValue("ETag").orElseThrow());
        assertThat(patched.statusCode()).as("PATCH form: %s", patched.body()).isEqualTo(200);
        return new App(id);
    }

    private void submit(String base, String token, UUID applicationId) throws Exception {
        HttpResponse<String> response = postJson(base, "/api/v1/applications/" + applicationId + "/submissions",
                token, null);
        assertThat(response.statusCode()).isEqualTo(202);
    }

    private UUID upload(String base, String token, UUID applicationId, String type, String filename, String mime,
            byte[] content) throws Exception {
        String boundary = "----docverify" + UUID.randomUUID();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"type\"\r\n\r\n" + type + "\r\n")
                .getBytes(StandardCharsets.UTF_8));
        body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + filename
                + "\"\r\nContent-Type: " + mime + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(content);
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        HttpResponse<String> response = http.send(
                HttpRequest.newBuilder(URI.create(base + "/api/v1/applications/" + applicationId + "/documents"))
                        .header("Authorization", "Bearer " + token)
                        .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                        .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray())).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).as("upload %s: %s", type, response.body()).isEqualTo(201);
        return UUID.fromString(JSON.readTree(response.body()).get("id").asString());
    }

    private static Map<String, Object> field(String name, String value) {
        Map<String, Object> field = new LinkedHashMap<>();
        field.put("field", name);
        field.put("value", value);
        field.put("confidence", 0.9);
        field.put("page", 1);
        field.put("box", null);
        return field;
    }

    private static Map<String, Object> result(UUID applicationId, UUID documentId, String detectedType,
            List<Map<String, Object>> fields) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("jobId", UUID.randomUUID().toString());
        body.put("applicationId", applicationId.toString());
        body.put("documentId", documentId.toString());
        body.put("detectedType", detectedType);
        body.put("documentStatus", null);
        body.put("fields", fields);
        return body;
    }

    private static byte[] pdf(String text) {
        return ("%PDF-1.4\n% " + text + "\n1 0 obj<<>>endobj\ntrailer<<>>\n%%EOF\n").getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] png(String text) {
        byte[] magic = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        byte[] rest = text.getBytes(StandardCharsets.UTF_8);
        byte[] out = new byte[magic.length + rest.length];
        System.arraycopy(magic, 0, out, 0, magic.length);
        System.arraycopy(rest, 0, out, magic.length, rest.length);
        return out;
    }

    private HttpResponse<String> postJson(String base, String path, String token, Object body) throws Exception {
        return sendJson(base, "POST", path, token, body);
    }

    private HttpResponse<String> sendJson(String base, String method, String path, String token, Object body,
            String... headers) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path));
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        for (int i = 0; i + 1 < headers.length; i += 2) {
            builder.header(headers[i], headers[i + 1]);
        }
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.header("Content-Type", "application/json");
            builder.method(method, HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
        }
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode getJson(String base, String path, String token) throws Exception {
        HttpResponse<String> response = http.send(
                HttpRequest.newBuilder(URI.create(base + path))
                        .header("Authorization", "Bearer " + token).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).as("GET %s: %s", path, response.body()).isEqualTo(200);
        return JSON.readTree(response.body());
    }

    private static List<String> categories(JsonNode findings) {
        List<String> result = new ArrayList<>();
        for (int i = 0; i < findings.size(); i++) {
            result.add(findings.get(i).get("category").asString());
        }
        return result;
    }

    private static String severityOf(JsonNode findings, String category) {
        List<String> severities = severitiesOf(findings, category);
        return severities.isEmpty() ? null : severities.get(0);
    }

    private static List<String> severitiesOf(JsonNode findings, String category) {
        List<String> result = new ArrayList<>();
        for (int i = 0; i < findings.size(); i++) {
            JsonNode finding = findings.get(i);
            if (category.equals(finding.get("category").asString())) {
                result.add(finding.get("severity").asString());
            }
        }
        return result;
    }
}
