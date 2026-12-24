package com.college.docverify.identity.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.Role;
import com.college.docverify.identity.domain.User;
import com.college.docverify.identity.domain.UserRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Checks a staff email and password. Five wrong attempts lock the account for 15 minutes. */
@Component
class StaffAuthenticator {

    static final int MAX_FAILURES = 5;
    static final Duration LOCK_FOR = Duration.ofMinutes(15);

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuditRecorder audit;
    private final String dummyHash;

    StaffAuthenticator(UserRepository users, PasswordEncoder passwordEncoder, AuditRecorder audit) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
        this.dummyHash = passwordEncoder.encode("not-a-real-password");   // equalises timing for unknown emails
    }

    /** Returns the user when email and password are right. Callers must use noRollbackFor so failure counts are kept. */
    User authenticate(String email, String password, Instant now) {
        String normalised = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        Optional<User> found = normalised.isEmpty() ? Optional.empty() : users.findByEmail(normalised);

        String hash = found.map(User::getPasswordHash).orElse(dummyHash);
        boolean passwordOk = password != null && hash != null && passwordEncoder.matches(password, hash);

        User user = found.orElse(null);
        if (user == null || !user.isActive() || user.getRole() == Role.APPLICANT) {
            audit.record(null, "LOGIN_FAILED", "USER", user == null ? null : user.getId(), "method=password");
            throw invalid();
        }
        if (user.isLocked(now)) {
            audit.record(null, "LOGIN_BLOCKED", "USER", user.getId(), "reason=locked");
            throw DocVerifyException.tooManyRequests("Too many failed attempts. Try again in a few minutes.");
        }
        if (!passwordOk) {
            recordFailure(user, now);
            throw invalid();
        }
        return user;
    }

    void recordFailure(User user, Instant now) {
        user.recordFailedLogin(now, MAX_FAILURES, LOCK_FOR);
        users.save(user);
        audit.record(null, "LOGIN_FAILED", "USER", user.getId(), "method=password");
    }

    static DocVerifyException invalid() {
        return DocVerifyException.unauthorized("invalid-credentials", "Invalid credentials",
                "The email, password or code is wrong.");
    }
}