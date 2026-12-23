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
import java.time.Instant;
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

    /** A staff account (password plus, in the next slice, TOTP). */
    public static User staff(String name, String email, Role role, String passwordHash, Instant now) {
        if (role == Role.APPLICANT) {
            throw new IllegalArgumentException("Use User.applicant for applicants");
        }
        User user = new User();
        user.name = name;
        user.email = email.toLowerCase(java.util.Locale.ROOT);
        user.role = role;
        user.status = UserStatus.ACTIVE;
        user.passwordHash = passwordHash;
        user.createdAt = now;
        return user;
    }

    public boolean isActive() {
        return status == UserStatus.ACTIVE;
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

    public Instant getCreatedAt() {
        return createdAt;
    }
}
