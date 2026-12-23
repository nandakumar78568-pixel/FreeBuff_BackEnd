package com.college.docverify.identity.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.IssuedToken;
import com.college.docverify.common.security.JwtTokenService;
import com.college.docverify.common.security.Role;
import com.college.docverify.identity.domain.ContactIdentifier;
import com.college.docverify.identity.domain.OtpChallenge;
import com.college.docverify.identity.domain.OtpChallengeRepository;
import com.college.docverify.identity.domain.User;
import com.college.docverify.identity.domain.UserRepository;
import java.time.Clock;
import java.time.Instant;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** POST /auth/session for applicants: email or mobile plus the one-time code. */
@Service
public class LoginWithOtp {

    static final int MAX_ATTEMPTS = 5;

    private final OtpChallengeRepository challenges;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService tokens;
    private final AuditRecorder audit;
    private final Clock clock;

    public LoginWithOtp(OtpChallengeRepository challenges, UserRepository users, PasswordEncoder passwordEncoder,
            JwtTokenService tokens, AuditRecorder audit, Clock clock) {
        this.challenges = challenges;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.audit = audit;
        this.clock = clock;
    }

    /** noRollbackFor: the failed-attempt counter and the LOGIN_FAILED audit row must survive the 401. */
    @Transactional(noRollbackFor = DocVerifyException.class)
    public IssuedToken execute(String rawIdentifier, String otp) {
        ContactIdentifier contact = ContactIdentifier.parse(rawIdentifier);
        Instant now = clock.instant();

        OtpChallenge challenge = challenges.findLatestUnexpired(contact.value(), now)
                .filter(c -> c.isUsable(now, MAX_ATTEMPTS))
                .orElse(null);
        if (challenge == null) {
            audit.record(null, "LOGIN_FAILED", "USER", null, "method=otp reason=no-active-code identifier=" + contact.masked());
            throw invalidCredentials();
        }

        if (otp == null || !passwordEncoder.matches(otp, challenge.getCodeHash())) {
            challenge.recordFailedAttempt();
            challenges.save(challenge);
            audit.record(null, "LOGIN_FAILED", "USER", null, "method=otp reason=wrong-code identifier=" + contact.masked());
            throw invalidCredentials();
        }

        challenge.consume(now);
        challenges.save(challenge);

        User user = users.findByContact(contact).orElseGet(() -> users.save(User.applicant(contact, now)));
        if (user.getRole() != Role.APPLICANT || !user.isActive()) {
            audit.record(null, "LOGIN_FAILED", "USER", user.getId(), "method=otp reason=not-an-active-applicant");
            throw invalidCredentials();
        }

        audit.record(new CurrentUser(user.getId(), user.getRole()), "LOGIN_SUCCEEDED", "USER", user.getId(), "method=otp");
        return tokens.issue(user.getId(), user.getRole());
    }

    private static DocVerifyException invalidCredentials() {
        return DocVerifyException.unauthorized("invalid-credentials", "Invalid credentials",
                "The code is invalid or has expired.");
    }
}
