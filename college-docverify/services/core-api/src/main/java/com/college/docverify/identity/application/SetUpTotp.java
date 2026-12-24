package com.college.docverify.identity.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.SecretCipher;
import com.college.docverify.identity.domain.Totp;
import com.college.docverify.identity.domain.User;
import com.college.docverify.identity.domain.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.OptionalLong;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Authenticator-app setup for staff. Both steps need the password, so no login is needed before the first
 * TOTP login: 1) begin: get a secret and a link for the QR code; 2) confirm: type the first code to switch it on.
 */
@Service
public class SetUpTotp {

    public record Setup(String secret, String otpauthUri) {
    }

    private final StaffAuthenticator staff;
    private final UserRepository users;
    private final SecretCipher cipher;
    private final AuditRecorder audit;
    private final Clock clock;
    private final String issuer;

    public SetUpTotp(StaffAuthenticator staff, UserRepository users, SecretCipher cipher, AuditRecorder audit,
            Clock clock, @Value("${docverify.security.totp-issuer:College DocVerify}") String issuer) {
        this.staff = staff;
        this.users = users;
        this.cipher = cipher;
        this.audit = audit;
        this.clock = clock;
        this.issuer = issuer;
    }

    @Transactional(noRollbackFor = DocVerifyException.class)
    public Setup begin(String email, String password) {
        Instant now = clock.instant();
        User user = staff.authenticate(email, password, now);
        if (user.isTotpEnabled()) {
            throw alreadyEnabled();
        }
        String secret = Totp.generateSecret();
        user.beginTotpSetup(cipher.encrypt(secret));
        users.save(user);
        audit.record(new CurrentUser(user.getId(), user.getRole()), "TOTP_SETUP_STARTED", "USER", user.getId(), null);
        return new Setup(secret, Totp.otpauthUri(issuer, user.getEmail(), secret));
    }

    @Transactional(noRollbackFor = DocVerifyException.class)
    public void confirm(String email, String password, String code) {
        Instant now = clock.instant();
        User user = staff.authenticate(email, password, now);
        if (user.isTotpEnabled()) {
            throw alreadyEnabled();
        }
        if (user.getTotpSecret() == null) {
            throw DocVerifyException.badRequest("totp-setup-not-started", "Setup not started",
                    "Start the authenticator setup first.");
        }
        OptionalLong step = Totp.matchStep(cipher.decrypt(user.getTotpSecret()), code == null ? null : code.trim(), now, null);
        if (step.isEmpty()) {
            staff.recordFailure(user, now);
            throw StaffAuthenticator.invalid();
        }
        user.enableTotp(step.getAsLong());
        users.save(user);
        audit.record(new CurrentUser(user.getId(), user.getRole()), "TOTP_ENABLED", "USER", user.getId(), null);
    }

    private static DocVerifyException alreadyEnabled() {
        return DocVerifyException.conflict("totp-already-enabled", "Authenticator already set up",
                "Ask an admin to reset it if you lost your device.");
    }
}