package com.college.docverify.documents.domain;

import java.time.Duration;
import java.util.Optional;

/** Port. Local disk in development; private S3 (or MinIO) in production. */
public interface DocumentStorage {

    void put(String key, byte[] content, String mime);

    byte[] get(String key);

    void delete(String key);

    /** A short-lived direct download URL, when the storage supports it (S3 presigned URL). */
    default Optional<String> presignedGetUrl(String key, Duration ttl) {
        return Optional.empty();
    }
}
