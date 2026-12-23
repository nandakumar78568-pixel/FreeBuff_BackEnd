package com.college.docverify.identity.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.identity.domain.ContactIdentifier;
import com.college.docverify.identity.domain.OtpChallenge;
import com.college.docverify.identity.domain.OtpChallengeRepository;
import com.college.docverify.notification.application.NotificationService;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * POST /auth/otp-requests. Always looks the same to the caller whether or not an account exists,
 * so it cannot be used to find out who has registered.
 */
@Service
public class RequestOtp {

    static final Duration VALID_FOR = Duration.ofMinutes(5);
    static final Duration THROTTLE_WINDOW = Duration.ofMinutes(15);
    static final int MAX_REQUESTS_PER_WINDOW = 5;

    private final OtpChallengeRepository challenges;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notifications;
    private final AuditRecorder audit;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public RequestOtp(OtpChallengeRepository challenges, PasswordEncoder passwordEncoder,
            NotificationService notifications, AuditRecorder audit, Clock clock) {
        this.challenges = challenges;
        this.passwordEncoder = passwordEncoder;
        this.notifications = notifications;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public void execute(String rawIdentifier) {
        ContactIdentifier contact = ContactIdentifier.parse(rawIdentifier);
        Instant now = clock.instant();

        if (challenges.countIssuedSince(contact.value(), now.minus(THROTTLE_WINDOW)) >= MAX_REQUESTS_PER_WINDOW) {
            throw DocVerifyException.tooManyRequests("Too many codes requested. Try again in a few minutes.");
        }

        String code = String.format("%06d", random.nextInt(1_000_000));
        challenges.save(OtpChallenge.issue(contact.value(), passwordEncoder.encode(code), now, VALID_FOR));
        notifications.sendLoginOtp(contact.value(), contact.email(), code, (int) VALID_FOR.toMinutes());
        audit.record(null, "OTP_REQUESTED", "USER", null, "identifier=" + contact.masked());
    }
}
