package com.college.docverify.identity.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.identity.domain.RefreshTokenRepository;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** DELETE /auth/session: log out. Always succeeds, so it reveals nothing about the token. */
@Service
public class EndSession {

    private final RefreshTokenRepository tokens;
    private final AuditRecorder audit;
    private final Clock clock;

    public EndSession(RefreshTokenRepository tokens, AuditRecorder audit, Clock clock) {
        this.tokens = tokens;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public void execute(String presented) {
        if (presented == null || presented.isBlank()) {
            return;
        }
        Instant now = clock.instant();
        tokens.findByTokenHash(SessionTokens.hash(presented)).ifPresent(token -> {
            tokens.revokeFamily(token.getFamilyId(), now);
            audit.record(null, "LOGOUT", "USER", token.getUserId(), null);
        });
    }
}