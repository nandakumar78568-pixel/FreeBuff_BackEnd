package com.college.docverify.documents.infrastructure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings under docverify.storage. type is "local" (dev/test) or "s3" (MinIO or AWS S3). */
@ConfigurationProperties(prefix = "docverify.storage")
public record StorageProperties(String type, String localDir, long linkTtlSeconds, S3 s3) {

    public record S3(String endpoint, String region, String bucket, String accessKey, String secretKey,
            boolean pathStyle) {
    }

    public long ttlSeconds() {
        return linkTtlSeconds > 0 ? linkTtlSeconds : 300;
    }
}
