package com.college.docverify.documents.infrastructure;

import com.college.docverify.documents.domain.DocumentStorage;
import java.net.URI;
import java.time.Duration;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

/**
 * S3 storage adapter. Works with Amazon S3 and with MinIO (free, self-hosted) through the endpoint setting.
 * Private bucket; downloads use short-lived presigned URLs.
 */
@Component
@ConditionalOnProperty(prefix = "docverify.storage", name = "type", havingValue = "s3")
class S3DocumentStorage implements DocumentStorage {

    private final S3Client client;
    private final S3Presigner presigner;
    private final String bucket;

    S3DocumentStorage(StorageProperties properties) {
        StorageProperties.S3 s3 = properties.s3();
        if (s3 == null || s3.bucket() == null || s3.bucket().isBlank()) {
            throw new IllegalStateException("docverify.storage.s3.bucket (env S3_BUCKET) is required for S3 storage");
        }
        String regionName = s3.region() == null || s3.region().isBlank() ? "us-east-1" : s3.region();
        Region region = Region.of(regionName);
        boolean hasKeys = s3.accessKey() != null && !s3.accessKey().isBlank()
                && s3.secretKey() != null && !s3.secretKey().isBlank();
        var credentials = hasKeys
                ? StaticCredentialsProvider.create(AwsBasicCredentials.create(s3.accessKey(), s3.secretKey()))
                : DefaultCredentialsProvider.create();
        S3Configuration serviceConfig = S3Configuration.builder()
                .pathStyleAccessEnabled(s3.pathStyle())
                .build();
        var clientBuilder = S3Client.builder()
                .region(region)
                .credentialsProvider(credentials)
                .serviceConfiguration(serviceConfig);
        var presignerBuilder = S3Presigner.builder()
                .region(region)
                .credentialsProvider(credentials)
                .serviceConfiguration(serviceConfig);
        if (s3.endpoint() != null && !s3.endpoint().isBlank()) {
            URI endpoint = URI.create(s3.endpoint());
            clientBuilder.endpointOverride(endpoint);
            presignerBuilder.endpointOverride(endpoint);
        }
        this.client = clientBuilder.build();
        this.presigner = presignerBuilder.build();
        this.bucket = s3.bucket();
    }

    @Override
    public void put(String key, byte[] content, String mime) {
        client.putObject(PutObjectRequest.builder().bucket(bucket).key(key).contentType(mime).build(),
                RequestBody.fromBytes(content));
    }

    @Override
    public byte[] get(String key) {
        ResponseBytes<GetObjectResponse> bytes = client.getObjectAsBytes(
                GetObjectRequest.builder().bucket(bucket).key(key).build());
        return bytes.asByteArray();
    }

    @Override
    public void delete(String key) {
        client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
    }

    @Override
    public Optional<String> presignedGetUrl(String key, Duration ttl) {
        GetObjectRequest get = GetObjectRequest.builder().bucket(bucket).key(key).build();
        GetObjectPresignRequest presign = GetObjectPresignRequest.builder()
                .signatureDuration(ttl)
                .getObjectRequest(get)
                .build();
        return Optional.of(presigner.presignGetObject(presign).url().toString());
    }
}
