package com.college.docverify.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.error.ErrorKind;
import com.college.docverify.identity.domain.RefreshToken;
import com.college.docverify.identity.domain.RefreshTokenRepository;
import com.college.docverify.identity.domain.UserRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RenewSessionTest {

    private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");

    private final RefreshTokenRepository tokens = mock(RefreshTokenRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final SessionTokens sessions = mock(SessionTokens.class);
    private final AuditRecorder audit = mock(AuditRecorder.class);
    private final RenewSession renew = new RenewSession(tokens, users, sessions, audit, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void anAlreadyUsedTokenClosesTheWholeLogin() {
        UUID family = UUID.randomUUID();
        RefreshToken old = RefreshToken.issue(UUID.randomUUID(), family, SessionTokens.hash("old-token"),
                NOW.minusSeconds(600), Duration.ofDays(7));
        old.markUsed(NOW.minusSeconds(300));
        when(tokens.findByTokenHash(SessionTokens.hash("old-token"))).thenReturn(Optional.of(old));

        assertThatThrownBy(() -> renew.execute("old-token"))
                .isInstanceOfSatisfying(DocVerifyException.class,
                        e -> assertThat(e.kind()).isEqualTo(ErrorKind.UNAUTHORIZED));

        verify(tokens).revokeFamily(eq(family), any());
        verify(sessions, never()).issue(any(), any(), any());
    }

    @Test
    void unknownOrMissingTokensAreRefused() {
        when(tokens.findByTokenHash(any())).thenReturn(Optional.empty());
        for (String bad : new String[] {null, "", "  ", "never-issued"}) {
            assertThatThrownBy(() -> renew.execute(bad)).isInstanceOf(DocVerifyException.class);
        }
        verify(sessions, never()).issue(any(), any(), any());
    }
}