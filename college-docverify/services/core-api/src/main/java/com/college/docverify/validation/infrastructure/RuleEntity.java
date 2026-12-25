package com.college.docverify.validation.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Persistence row of one version of a rule. Rule versions are never edited, only added. */
@Entity
@Table(name = "rules")
class RuleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false, length = 64)
    private String code;

    @Column(nullable = false, updatable = false, length = 200)
    private String name;

    @Column(nullable = false, updatable = false, length = 40)
    private String type;

    /** JSON object of rule parameters (kept as text so the schema stays simple). */
    @Column(nullable = false, updatable = false)
    private String params;

    @Column(nullable = false, updatable = false, length = 16)
    private String severity;

    @Column(nullable = false, updatable = false)
    private int version;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected RuleEntity() {
    }

    static RuleEntity of(String code, String name, String type, String params, String severity, int version,
            Instant now) {
        RuleEntity e = new RuleEntity();
        e.code = code;
        e.name = name;
        e.type = type;
        e.params = params;
        e.severity = severity;
        e.version = version;
        e.active = true;
        e.createdAt = now;
        return e;
    }

    void deactivate() {
        this.active = false;
    }

    UUID getId() {
        return id;
    }

    String getCode() {
        return code;
    }

    String getName() {
        return name;
    }

    String getType() {
        return type;
    }

    String getParams() {
        return params;
    }

    String getSeverity() {
        return severity;
    }

    int getVersion() {
        return version;
    }

    boolean isActive() {
        return active;
    }
}
