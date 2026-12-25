package com.college.docverify.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.college.docverify.documents.domain.DocumentStorage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;

/**
 * S3 storage adapter against SeaweedFS (free, Apache-2.0, self-hosted S3). Checks put, get,
 * delete and a short-lived presigned URL that another HTTP client can fetch without credentials.
 */
@Testcontainers
@SpringBootTest
@ActiveProfiles("dev")
class S3StorageIntegrationTest {

    private static final String ACCESS_KEY = "minioadmin";
    private static final String SECRET_KEY = "minioadmin";
    private static final String BUCKET = "docverify-it";

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18");

    @Container
    static final GenericContainer<?> SEAWEEDFS = new GenericContainer<>("chrislusf/seaweedfs:latest")
            .withCommand("server", "-s3", "-dir=/data")
            .withExposedPorts(8333)
            .waitingFor(Wait.forHttp("/").forPort(8333)
                    .withStartupTimeout(Duration.ofSeconds(120)));

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) throws Exception {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("docverify.ai.base-url", () -> "");
        registry.add("docverify.storage.type", () -> "s3");
        registry.add("docverify.storage.link-ttl-seconds", () -> "60");
        registry.add("docverify.storage.s3.endpoint", S3StorageIntegrationTest::minioUrl);
        registry.add("docverify.storage.s3.region", () -> "us-east-1");
        registry.add("docverify.storage.s3.bucket", () -> BUCKET);
        registry.add("docverify.storage.s3.access-key", () -> ACCESS_KEY);
        registry.add("docverify.storage.s3.secret-key", () -> SECRET_KEY);
        registry.add("docverify.storage.s3.path-style", () -> "true");
        registry.add("docverify.notification.outbox-initial-delay-ms", () -> "600000");
        registry.add("docverify.notification.outbox-poll-interval-ms", () -> "600000");
        Files.createTempDirectory("docverify-s3-");
    }

    static String minioUrl() {
        return "http://" + SEAWEEDFS.getHost() + ":" + SEAWEEDFS.getMappedPort(8333);
    }

    @Autowired
    DocumentStorage storage;

    @Test
    void putGetDeleteAndPresignedUrlAgainstSeaweedFs() throws Exception {
        try (S3Client admin = S3Client.builder()
                .endpointOverride(URI.create(minioUrl()))
                .region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(ACCESS_KEY, SECRET_KEY)))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                .build()) {
            admin.createBucket(CreateBucketRequest.builder().bucket(BUCKET).build());
        }

        byte[] content = "%PDF-1.4 test content for MinIO".getBytes(StandardCharsets.UTF_8);
        String key = "applications/test/" + java.util.UUID.randomUUID();
        storage.put(key, content, "application/pdf");
        assertThat(storage.get(key)).isEqualTo(content);

        Optional<String> url = storage.presignedGetUrl(key, Duration.ofSeconds(60));
        assertThat(url).isPresent();
        assertThat(url.get()).contains(BUCKET).contains("X-Amz-Signature");
        HttpResponse<byte[]> download = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create(url.get())).GET().build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertThat(download.statusCode()).isEqualTo(200);
        assertThat(download.body()).isEqualTo(content);

        storage.delete(key);
        HttpResponse<byte[]> afterDelete = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create(url.get())).GET().build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertThat(afterDelete.statusCode()).isEqualTo(404);
    }
}
