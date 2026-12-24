package com.college.docverify.identity.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.identity.domain.RefreshToken;
import com.college.docverify.identity.domain.RefreshTokenRepository;
import com.college.docverify.identity.domain.User;
import com.college.docverify.identity.domain.UserRepository;
import java.time.Clock;
import java.time.Instant;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** PUT /auth/session: swaps a valid refresh token for a new access token and a new refresh token (rotation). */
@Service
public class RenewSession {

    private final RefreshTokenRepository tokens;
    private final UserRepository users;
    private final SessionTokens sessions;
    private final AuditRecorder audit;
    private final Clock clock;

    public RenewSession(RefreshTokenRepository tokens, UserRepository users, SessionTokens sessions,
            AuditRecorder audit, Clock clock) {
        this.tokens = tokens;
        this.users = users;
        this.sessions = sessions;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(noRollbackFor = DocVerifyException.class)
    public Session execute(String presented) {
        if (presented == null || presented.isBlank()) {
            throw invalid();
        }
        Instant now = clock.instant();
        RefreshToken token = tokens.findByTokenHash(SessionTokens.hash(presented)).orElseThrow(RenewSession::invalid);

        if (token.getUsedAt() != null) {
            // An old token came back: somebody has a copy. Close every session that came from this login.
            tokens.revokeFamily(token.getFamilyId(), now);
            audit.record(null, "REFRESH_TOKEN_REUSE", "USER", token.getUserId(), "all sessions of this login were closed");
            throw invalid();
        }
        if (!token.isActive(now)) {
            throw invalid();
        }
        User user = users.findById(token.getUserId()).filter(User::isActive).orElseThrow(RenewSession::invalid);

        token.markUsed(now);
        try {
            tokens.save(token);
        } catch (OptimisticLockingFailureException e) {
            throw invalid();        // two requests used the same token at the same moment
        }
        return sessions.issue(user, token.getFamilyId(), now);
    }

    private static DocVerifyException invalid() {
        return DocVerifyException.unauthorized("invalid-session", "Session expired", "Log in again.");
    }
}