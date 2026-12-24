package com.college.docverify.documents.domain;

/** Port. Local disk in development; private, KMS-encrypted S3 in production (Part 5). */
public interface DocumentStorage {

    void put(String key, byte[] content, String mime);

    byte[] get(String key);

    void delete(String key);
}