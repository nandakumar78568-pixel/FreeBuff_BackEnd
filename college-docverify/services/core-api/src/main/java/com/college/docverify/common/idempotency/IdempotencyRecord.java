package com.college.docverify.common.idempotency;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** One request that carried an Idempotency-Key. Its stored response is replayed if the client retries. */
@Entity
@Table(name = "idempotency_keys")
public class IdempotencyRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID userId;

    @Column(nullable = false, updatable = false, length = 100)
    private String idemKey;

    @Column(nullable = false, updatable = false, length = 10)
    private String method;

    @Column(nullable = false, updatable = false, length = 200)
    private String path;

    private Integer status;

    @Column(length = 100)
    private String contentType;

    @Column(length = 300)
    private String location;

    @Column(length = 100)
    private String etag;

    private String body;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant completedAt;

    protected IdempotencyRecord() {
    }

    static IdempotencyRecord begin(UUID userId, String key, String method, String path, Instant now) {
        IdempotencyRecord r = new IdempotencyRecord();
        r.userId = userId;
        r.idemKey = key;
        r.method = method;
        r.path = path;
        r.createdAt = now;
        return r;
    }

    void complete(int status, String contentType, String location, String etag, String body, Instant now) {
        this.status = status;
        this.contentType = contentType;
        this.location = location;
        this.etag = etag;
        this.body = body;
        this.completedAt = now;
    }

    public boolean isCompleted() {
        return status != null;
    }

    public UUID getId() {
        return id;
    }

    public String getPath() {
        return path;
    }

    public Integer getStatus() {
        return status;
    }

    public String getContentType() {
        return contentType;
    }

    public String getLocation() {
        return location;
    }

    public String getEtag() {
        return etag;
    }

    public String getBody() {
        return body;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}