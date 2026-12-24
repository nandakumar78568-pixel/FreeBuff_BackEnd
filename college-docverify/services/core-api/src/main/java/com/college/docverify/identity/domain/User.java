package com.college.docverify.identity.domain;

import com.college.docverify.common.security.Role;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(length = 120)
    private String name;

    @Column(length = 254)
    private String email;

    @Column(length = 20)
    private String mobile;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private UserStatus status;

    @Column(length = 100)
    private String passwordHash;

    /** Encrypted (AES-GCM) Base32 secret. Set when setup starts, trusted only once totpEnabled is true. */
    @Column(length = 200)
    private String totpSecret;

    @Column(nullable = false)
    private boolean totpEnabled;

    private Long lastTotpStep;

    @Column(nullable = false)
    private int failedLogins;

    private Instant lockedUntil;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected User() {
    }

    /** A new applicant, created the first time they prove they own an email or mobile number. */
    public static User applicant(ContactIdentifier contact, Instant now) {
        User user = new User();
        user.role = Role.APPLICANT;
        user.status = UserStatus.ACTIVE;
        user.createdAt = now;
        if (contact.email()) {
            user.email = contact.value();
        } else {
            user.mobile = contact.value();
        }
        return user;
    }

    /** A staff account: password plus an authenticator app (TOTP). */
    public static User staff(String name, String email, Role role, String passwordHash, Instant now) {
        if (role == Role.APPLICANT) {
            throw new IllegalArgumentException("Use User.applicant for applicants");
        }
        User user = new User();
        user.name = name;
        user.email = email.toLowerCase(Locale.ROOT);
        user.role = role;
        user.status = UserStatus.ACTIVE;
        user.passwordHash = passwordHash;
        user.createdAt = now;
        return user;
    }

    public boolean isActive() {
        return status == UserStatus.ACTIVE;
    }

    // ---- lockout after repeated failures ----

    public boolean isLocked(Instant now) {
        return lockedUntil != null && now.isBefore(lockedUntil);
    }

    public void recordFailedLogin(Instant now, int maxFailures, Duration lockFor) {
        failedLogins++;
        if (failedLogins >= maxFailures) {
            lockedUntil = now.plus(lockFor);
            failedLogins = 0;
        }
    }

    public void recordSuccessfulLogin() {
        failedLogins = 0;
        lockedUntil = null;
    }

    // ---- TOTP ----

    public void beginTotpSetup(String encryptedSecret) {
        this.totpSecret = encryptedSecret;
        this.totpEnabled = false;
        this.lastTotpStep = null;
    }

    public void enableTotp(long usedStep) {
        this.totpEnabled = true;
        this.lastTotpStep = usedStep;
    }

    public void useTotpStep(long step) {
        this.lastTotpStep = step;
    }

    public void resetTotp() {
        this.totpSecret = null;
        this.totpEnabled = false;
        this.lastTotpStep = null;
    }

    // ---- admin changes ----

    public void changePasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void rename(String name) {
        this.name = name;
    }

    public void changeRole(Role newRole) {
        if (!role.isStaff() || !newRole.isStaff()) {
            throw new IllegalArgumentException("Only staff roles can be changed to other staff roles");
        }
        this.role = newRole;
    }

    public void disable() {
        this.status = UserStatus.DISABLED;
    }

    public void enable() {
        this.status = UserStatus.ACTIVE;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getMobile() {
        return mobile;
    }

    public Role getRole() {
        return role;
    }

    public UserStatus getStatus() {
        return status;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getTotpSecret() {
        return totpSecret;
    }

    public boolean isTotpEnabled() {
        return totpEnabled;
    }

    public Long getLastTotpStep() {
        return lastTotpStep;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}