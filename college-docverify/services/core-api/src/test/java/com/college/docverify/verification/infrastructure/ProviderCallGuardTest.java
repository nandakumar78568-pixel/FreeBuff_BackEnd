package com.college.docverify.verification.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.college.docverify.verification.domain.ProviderUnavailableException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class ProviderCallGuardTest {

    private static final class MutableClock extends Clock {
        Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private static VerificationProperties properties(int maxAttempts, int threshold, long openSeconds) {
        return new VerificationProperties(new VerificationProperties.DigiLocker("", "", "", "", 0, 0),
                new VerificationProperties.Qr("x"), new VerificationProperties.Retry(maxAttempts, 0),
                new VerificationProperties.Circuit(threshold, openSeconds));
    }

    private static ProviderCallGuard guard(VerificationProperties properties, Clock clock) {
        return new ProviderCallGuard(properties, new InMemoryCircuitStateStore(properties, clock));
    }

    @Test
    void retriesUntilTheCallSucceeds() {
        ProviderCallGuard guard = guard(properties(3, 5, 30),
                new MutableClock(Instant.parse("2026-12-20T10:00:00Z")));
        AtomicInteger calls = new AtomicInteger();
        ProviderCallGuard.Attempted<String> result = guard.call("DIGILOCKER", () -> {
            if (calls.incrementAndGet() < 3) {
                throw new IllegalStateException("timeout");
            }
            return "ok";
        });
        assertThat(result.value()).isEqualTo("ok");
        assertThat(result.attempts()).isEqualTo(3);
        assertThat(calls.get()).isEqualTo(3);
    }

    @Test
    void stopsAfterMaxAttemptsAndReportsAttempts() {
        ProviderCallGuard guard = guard(properties(3, 5, 30),
                new MutableClock(Instant.parse("2026-12-20T10:00:00Z")));
        AtomicInteger calls = new AtomicInteger();
        assertThatThrownBy(() -> guard.call("DIGILOCKER", () -> {
            calls.incrementAndGet();
            throw new IllegalStateException("HTTP 503");
        })).isInstanceOfSatisfying(ProviderUnavailableException.class, e -> {
            assertThat(e.attempts()).isEqualTo(3);
            assertThat(e.getMessage()).contains("HTTP 503").contains("after 3 attempt(s)");
        });
        assertThat(calls.get()).isEqualTo(3);
    }

    @Test
    void opensAfterThresholdThenFailsFastAndRecoversAfterCooldown() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-20T10:00:00Z"));
        ProviderCallGuard guard = guard(properties(2, 2, 30), clock);
        AtomicInteger calls = new AtomicInteger();

        // First call: 2 failed attempts -> threshold 2 reached -> circuit opens.
        assertThatThrownBy(() -> guard.call("DIGILOCKER", () -> {
            calls.incrementAndGet();
            throw new IllegalStateException("down");
        })).isInstanceOf(ProviderUnavailableException.class);
        assertThat(calls.get()).isEqualTo(2);

        // While open: fails at once, no call reaches the provider.
        assertThatThrownBy(() -> guard.call("DIGILOCKER", () -> {
            calls.incrementAndGet();
            return "ok";
        })).isInstanceOfSatisfying(ProviderUnavailableException.class, e -> {
            assertThat(e.attempts()).isZero();
            assertThat(e.getMessage()).contains("Circuit for DIGILOCKER is open");
        });
        assertThat(calls.get()).isEqualTo(2);

        // After the cooldown a trial call succeeds and closes the circuit.
        clock.now = clock.now.plusSeconds(31);
        ProviderCallGuard.Attempted<String> recovered = guard.call("DIGILOCKER", () -> {
            calls.incrementAndGet();
            return "ok";
        });
        assertThat(recovered.value()).isEqualTo("ok");
        assertThat(calls.get()).isEqualTo(3);

        // Circuits are separate per provider.
        assertThat(guard.call("QR", () -> "local").value()).isEqualTo("local");
    }

    @Test
    void aFailedTrialReopensTheCircuit() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-20T10:00:00Z"));
        ProviderCallGuard guard = guard(properties(1, 1, 30), clock);
        assertThatThrownBy(() -> guard.call("QR", () -> {
            throw new IllegalStateException("bad");
        })).isInstanceOf(ProviderUnavailableException.class);

        clock.now = clock.now.plusSeconds(31);
        AtomicInteger calls = new AtomicInteger();
        assertThatThrownBy(() -> guard.call("QR", () -> {
            calls.incrementAndGet();
            throw new IllegalStateException("still bad");
        })).isInstanceOfSatisfying(ProviderUnavailableException.class,
                e -> assertThat(e.attempts()).isEqualTo(1));
        assertThat(calls.get()).isEqualTo(1);

        // Immediately open again.
        assertThatThrownBy(() -> guard.call("QR", () -> {
            calls.incrementAndGet();
            return "ok";
        })).isInstanceOfSatisfying(ProviderUnavailableException.class,
                e -> assertThat(e.attempts()).isZero());
        assertThat(calls.get()).isEqualTo(1);
    }
}
