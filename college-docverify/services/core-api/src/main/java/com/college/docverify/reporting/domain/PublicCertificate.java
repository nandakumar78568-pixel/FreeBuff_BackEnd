package com.college.docverify.reporting.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A public check code issued when an admission officer approves an application. One per application. */
@Entity
@Table(name = "public_certificates")
public class PublicCertificate {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false, length = 32)
    private String code;

    @Column(name = "application_id", nullable = false, updatable = false)
    private UUID applicationId;

    @Column(name = "decision_id", updatable = false)
    private UUID decisionId;

    @Column(name = "issued_at", nullable = false, updatable = false)
    private Instant issuedAt;

    protected PublicCertificate() {
    }

    public static PublicCertificate issue(String code, UUID applicationId, UUID decisionId, Instant now) {
        PublicCertificate certificate = new PublicCertificate();
        certificate.code = code;
        certificate.applicationId = applicationId;
        certificate.decisionId = decisionId;
        certificate.issuedAt = now;
        return certificate;
    }

    public UUID getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public UUID getApplicationId() {
        return applicationId;
    }

    public UUID getDecisionId() {
        return decisionId;
    }

    public Instant getIssuedAt() {
        return issuedAt;
    }
}
