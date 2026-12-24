package com.college.docverify.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.college.docverify.common.security.Role;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class UserTest {

    private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");

    private User verifier() {
        return User.staff("Vera", "verifier@college.test", Role.VERIFIER, "hash", NOW);
    }

    @Test
    void fifthFailedLoginLocksTheAccountForFifteenMinutes() {
        User user = verifier();
        for (int i = 0; i < 4; i++) {
            user.recordFailedLogin(NOW, 5, Duration.ofMinutes(15));
        }
        assertThat(user.isLocked(NOW)).isFalse();
        user.recordFailedLogin(NOW, 5, Duration.ofMinutes(15));
        assertThat(user.isLocked(NOW.plusSeconds(60))).isTrue();
        assertThat(user.isLocked(NOW.plus(Duration.ofMinutes(16)))).isFalse();
    }

    @Test
    void successfulLoginClearsTheFailureCount() {
        User user = verifier();
        for (int i = 0; i < 4; i++) {
            user.recordFailedLogin(NOW, 5, Duration.ofMinutes(15));
        }
        user.recordSuccessfulLogin();
        user.recordFailedLogin(NOW, 5, Duration.ofMinutes(15));
        assertThat(user.isLocked(NOW)).isFalse();
    }

    @Test
    void totpIsOffUntilConfirmedAndCanBeReset() {
        User user = verifier();
        user.beginTotpSetup("encrypted-secret");
        assertThat(user.isTotpEnabled()).isFalse();
        user.enableTotp(123L);
        assertThat(user.isTotpEnabled()).isTrue();
        assertThat(user.getLastTotpStep()).isEqualTo(123L);
        user.resetTotp();
        assertThat(user.isTotpEnabled()).isFalse();
        assertThat(user.getTotpSecret()).isNull();
    }

    @Test
    void onlyStaffCanChangeToAnotherStaffRole() {
        User user = verifier();
        user.changeRole(Role.AUDITOR);
        assertThat(user.getRole()).isEqualTo(Role.AUDITOR);
        assertThatThrownBy(() -> user.changeRole(Role.APPLICANT)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> user.changeRole(Role.SERVICE)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void disablingAndEnablingChangesActiveState() {
        User user = verifier();
        user.disable();
        assertThat(user.isActive()).isFalse();
        user.enable();
        assertThat(user.isActive()).isTrue();
    }
}