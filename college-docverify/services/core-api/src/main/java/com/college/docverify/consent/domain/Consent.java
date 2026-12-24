package com.college.docverify.consent.domain;

import com.college.docverify.common.model.ConsentPurpose;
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

/** One consent for one stated purpose, tied to the version of the notice the person saw. Withdrawn, never deleted. */
@Entity
@Table(name = "consents")
public class Consent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 40)
    private ConsentPurpose purpose;

    @Column(nullable = false, updatable = false, length = 40)
    private String noticeVersion;

    @Column(nullable = false, updatable = false)
    private Instant grantedAt;

    private Instant withdrawnAt;

    protected Consent() {
    }

    public static Consent grant(UUID userId, ConsentPurpose purpose, String noticeVersion, Instant now) {
        Consent consent = new Consent();
        consent.userId = userId;
        consent.purpose = purpose;
        consent.noticeVersion = noticeVersion;
        consent.grantedAt = now;
        return consent;
    }

    public void withdraw(Instant now) {
        if (withdrawnAt == null) {
            withdrawnAt = now;
        }
    }

    public boolean isActive() {
        return withdrawnAt == null;
    }

    public boolean isOwnedBy(UUID id) {
        return userId.equals(id);
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public ConsentPurpose getPurpose() {
        return purpose;
    }

    public String getNoticeVersion() {
        return noticeVersion;
    }

    public Instant getGrantedAt() {
        return grantedAt;
    }

    public Instant getWithdrawnAt() {
        return withdrawnAt;
    }
}