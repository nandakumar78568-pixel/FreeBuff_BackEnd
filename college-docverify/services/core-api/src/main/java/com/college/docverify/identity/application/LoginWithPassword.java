package com.college.docverify.identity.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.SecretCipher;
import com.college.docverify.common.security.SecurityProperties;
import com.college.docverify.identity.domain.Totp;
import com.college.docverify.identity.domain.User;
import com.college.docverify.identity.domain.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.OptionalLong;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** POST /auth/session for staff: email + password + the 6-digit code from the authenticator app. */
@Service
public class LoginWithPassword {

    private final StaffAuthenticator staff;
    private final UserRepository users;
    private final SecretCipher cipher;
    private final SessionTokens sessions;
    private final AuditRecorder audit;
    private final SecurityProperties properties;
    private final Clock clock;

    public LoginWithPassword(StaffAuthenticator staff, UserRepository users, SecretCipher cipher,
            SessionTokens sessions, AuditRecorder audit, SecurityProperties properties, Clock clock) {
        this.staff = staff;
        this.users = users;
        this.cipher = cipher;
        this.sessions = sessions;
        this.audit = audit;
        this.properties = properties;
        this.clock = clock;
    }

    /** noRollbackFor: failure counters and audit rows must survive the 401. */
    @Transactional(noRollbackFor = DocVerifyException.class)
    public Session execute(String email, String password, String totpCode) {
        Instant now = clock.instant();
        User user = staff.authenticate(email, password, now);

        if (user.isTotpEnabled()) {
            if (totpCode == null || totpCode.isBlank()) {
                throw DocVerifyException.unauthorized("totp-required", "Verification code required",
                        "Enter the 6-digit code from your authenticator app.");
            }
            OptionalLong step = Totp.matchStep(cipher.decrypt(user.getTotpSecret()), totpCode.trim(), now,
                    user.getLastTotpStep());
            if (step.isEmpty()) {
                staff.recordFailure(user, now);
                throw StaffAuthenticator.invalid();
            }
            user.useTotpStep(step.getAsLong());
        } else if (properties.requireStaffTotp()) {
            throw DocVerifyException.unauthorized("totp-enrollment-required", "Authenticator setup required",
                    "Set up an authenticator app before you log in.");
        }

        user.recordSuccessfulLogin();
        users.save(user);
        audit.record(new CurrentUser(user.getId(), user.getRole()), "LOGIN_SUCCEEDED", "USER", user.getId(),
                "method=password totp=" + user.isTotpEnabled());
        return sessions.open(user, now);
    }
}