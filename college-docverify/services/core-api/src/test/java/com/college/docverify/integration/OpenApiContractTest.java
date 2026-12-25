package com.college.docverify.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Contract test: the OpenAPI document produced by the running API must match docs/openapi.yaml.
 * Regenerate the file with:  mvn -B test -Dtest=OpenApiContractTest -Dopenapi.update=true
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class OpenApiContractTest {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) throws Exception {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("docverify.ai.base-url", () -> "");
        String storageDir = Files.createTempDirectory("docverify-openapi-").toString();
        registry.add("docverify.storage.local-dir", () -> storageDir);
    }

    @LocalServerPort
    int port;

    @Test
    void openApiDocumentMatchesTheContractFile() throws Exception {
        HttpResponse<String> response = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/v3/api-docs.yaml")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).as("GET /v3/api-docs.yaml: %s",
                response.body().length() > 300 ? response.body().substring(0, 300) : response.body())
                .isEqualTo(200);
        String live = normalize(response.body(), port);
        Path contract = Path.of("..", "..", "docs", "openapi.yaml").normalize();
        if (Boolean.getBoolean("openapi.update")) {
            Files.createDirectories(contract.getParent());
            Files.writeString(contract, live, StandardCharsets.UTF_8);
            return;
        }
        assertThat(contract).as("docs/openapi.yaml is missing; run with -Dopenapi.update=true").exists();
        String expected = normalize(Files.readString(contract, StandardCharsets.UTF_8), 8080);
        assertThat(live).as("OpenAPI changed; run: mvn -B test -Dtest=OpenApiContractTest -Dopenapi.update=true")
                .isEqualTo(expected);
    }

    private static String normalize(String yaml, int serverPort) {
        return yaml.replace("\r\n", "\n")
                .replace("http://localhost:" + serverPort, "http://localhost:8080")
                .strip();
    }
}
