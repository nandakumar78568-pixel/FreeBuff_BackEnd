package com.college.docverify.identity.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import com.college.docverify.identity.domain.PasswordPolicy;
import com.college.docverify.identity.domain.RefreshTokenRepository;
import com.college.docverify.identity.domain.User;
import com.college.docverify.identity.domain.UserRepository;
import java.time.Clock;
import java.time.Instant;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** POST /me/password-changes (staff). Every other session of the user is closed afterwards. */
@Service
public class ChangePassword {

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final AuditRecorder audit;
    private final Clock clock;

    public ChangePassword(UserRepository users, RefreshTokenRepository refreshTokens, PasswordEncoder passwordEncoder,
            AuditRecorder audit, Clock clock) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(noRollbackFor = DocVerifyException.class)
    public void execute(CurrentUser me, String currentPassword, String newPassword) {
        if (me.is(Role.APPLICANT)) {
            throw DocVerifyException.forbidden("Applicants log in with a one-time code and have no password.");
        }
        User user = users.findById(me.id()).orElseThrow(() -> DocVerifyException.unauthorized(
                "unknown-user", "Unknown user", "This account no longer exists."));
        if (user.getPasswordHash() == null || !passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            audit.record(me, "PASSWORD_CHANGE_FAILED", "USER", user.getId(), null);
            throw DocVerifyException.unauthorized("invalid-credentials", "Invalid credentials",
                    "The current password is wrong.");
        }
        PasswordPolicy.check(newPassword);
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw DocVerifyException.businessRule("same-password", "Choose a different password",
                    "The new password must differ from the current one.");
        }
        Instant now = clock.instant();
        user.changePasswordHash(passwordEncoder.encode(newPassword));
        users.save(user);
        refreshTokens.revokeAllForUser(user.getId(), now);
        audit.record(me, "PASSWORD_CHANGED", "USER", user.getId(), null);
    }
}