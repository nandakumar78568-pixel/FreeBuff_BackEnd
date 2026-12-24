package com.college.docverify.identity.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.identity.domain.RefreshTokenRepository;
import com.college.docverify.identity.domain.User;
import com.college.docverify.identity.domain.UserRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** POST /users/{id}/totp-resets: a staff member lost their phone. They set up the authenticator app again. */
@Service
public class ResetTotp {

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final AuditRecorder audit;
    private final Clock clock;

    public ResetTotp(UserRepository users, RefreshTokenRepository refreshTokens, AuditRecorder audit, Clock clock) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public void execute(CurrentUser me, UUID id) {
        AdminOnly.require(me);
        User user = users.findById(id).orElseThrow(() -> DocVerifyException.notFound("User not found."));
        user.resetTotp();
        users.save(user);
        refreshTokens.revokeAllForUser(user.getId(), clock.instant());
        audit.record(me, "TOTP_RESET", "USER", user.getId(), null);
    }
}