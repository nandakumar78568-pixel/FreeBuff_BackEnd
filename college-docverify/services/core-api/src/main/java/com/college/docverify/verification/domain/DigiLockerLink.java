package com.college.docverify.verification.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * One DigiLocker consent link of an applicant. PENDING holds the one-time state and PKCE
 * verifier of an open consent redirect; LINKED holds the encrypted OAuth tokens after the
 * applicant approved the consent on DigiLocker. Rows are history, never deleted.
 */
@Entity
@Table(name = "digilocker_links")
public class DigiLockerLink {

    /** How long an open consent redirect is valid. */
    public static final long PENDING_TTL_SECONDS = 900;

    public enum Status {
        PENDING, LINKED, FAILED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(nullable = false, unique = true, updatable = false, length = 64)
    private String state;

    @Column(name = "code_verifier", nullable = false, updatable = false, length = 128)
    private String codeVerifier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Status status;

    @Column(name = "access_token", length = 4000)
    private String accessToken;

    @Column(name = "refresh_token", length = 4000)
    private String refreshToken;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "consent_valid_till")
    private Instant consentValidTill;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "linked_at")
    private Instant linkedAt;

    protected DigiLockerLink() {
    }

    public static DigiLockerLink start(UUID userId, String state, String codeVerifier, Instant now) {
        DigiLockerLink link = new DigiLockerLink();
        link.userId = userId;
        link.state = state;
        link.codeVerifier = codeVerifier;
        link.status = Status.PENDING;
        link.createdAt = now;
        return link;
    }

    public boolean isPending(Instant now) {
        return status == Status.PENDING && now.isBefore(createdAt.plusSeconds(PENDING_TTL_SECONDS));
    }

    public boolean isLinked() {
        return status == Status.LINKED;
    }

    /** Stores the tokens (already encrypted) after the applicant approved the consent. */
    public void markLinked(String encryptedAccessToken, String encryptedRefreshToken, Instant expiresAt,
            Instant consentValidTill, Instant now) {
        if (status != Status.PENDING) {
            return;
        }
        this.status = Status.LINKED;
        this.accessToken = encryptedAccessToken;
        this.refreshToken = encryptedRefreshToken;
        this.expiresAt = expiresAt;
        this.consentValidTill = consentValidTill;
        this.linkedAt = now;
    }

    /** Stores refreshed tokens on an already linked row. */
    public void updateToken(String encryptedAccessToken, String encryptedRefreshToken, Instant expiresAt,
            Instant consentValidTill) {
        if (status != Status.LINKED) {
            return;
        }
        this.accessToken = encryptedAccessToken;
        if (encryptedRefreshToken != null) {
            this.refreshToken = encryptedRefreshToken;
        }
        this.expiresAt = expiresAt;
        this.consentValidTill = consentValidTill;
    }

    public void markFailed() {
        if (status == Status.PENDING) {
            this.status = Status.FAILED;
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getState() {
        return state;
    }

    public String getCodeVerifier() {
        return codeVerifier;
    }

    public Status getStatus() {
        return status;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getConsentValidTill() {
        return consentValidTill;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLinkedAt() {
        return linkedAt;
    }
}
