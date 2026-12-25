package com.college.docverify.verification.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.college.docverify.verification.domain.ProviderUnavailableException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Shared circuit state in a real Redis (free, open source): an open circuit is seen by every API instance. */
@Testcontainers
class RedisCircuitStateStoreTest {

    @Container
    static final GenericContainer<?> REDIS = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-25T10:00:00Z"), ZoneOffset.UTC);

    private static VerificationProperties properties() {
        return new VerificationProperties(new VerificationProperties.DigiLocker("", "", "", "", 0, 0),
                new VerificationProperties.Qr("x"), new VerificationProperties.Retry(1, 0),
                new VerificationProperties.Circuit(2, 30));
    }

    private static String redisUrl() {
        return "redis://" + REDIS.getHost() + ":" + REDIS.getMappedPort(6379) + "/2";
    }

    @Test
    void failuresOnOneInstanceOpenTheCircuitOnAnotherInstance() {
        VerificationProperties properties = properties();
        ProviderCallGuard first = new ProviderCallGuard(properties,
                new RedisCircuitStateStore(properties, CLOCK, redisUrl()));
        ProviderCallGuard second = new ProviderCallGuard(properties,
                new RedisCircuitStateStore(properties, CLOCK, redisUrl()));

        // Two failed calls on the first instance open the circuit (threshold 2).
        for (int i = 0; i < 2; i++) {
            assertThatThrownBy(() -> first.call("DIGILOCKER", () -> {
                throw new IllegalStateException("HTTP 503");
            })).isInstanceOf(ProviderUnavailableException.class);
        }

        // The second instance fails fast without calling the provider.
        int[] calls = {0};
        assertThatThrownBy(() -> second.call("DIGILOCKER", () -> {
            calls[0]++;
            return "ok";
        })).isInstanceOfSatisfying(ProviderUnavailableException.class, e -> {
            assertThat(e.attempts()).isZero();
            assertThat(e.getMessage()).contains("Circuit for DIGILOCKER is open");
        });
        assertThat(calls[0]).isZero();

        // Another provider has its own circuit.
        assertThat(second.call("QR", () -> "local").value()).isEqualTo("local");

        // A success (closing the circuit) on one instance opens the way for both.
        new RedisCircuitStateStore(properties, CLOCK, redisUrl()).recordSuccess("DIGILOCKER");
        assertThat(second.call("DIGILOCKER", () -> "ok").value()).isEqualTo("ok");
    }

    @Test
    void unreachableRedisFallsBackToLocalState() {
        VerificationProperties properties = properties();
        RedisCircuitStateStore store = new RedisCircuitStateStore(properties, CLOCK,
                "redis://127.0.0.1:1/0");
        ProviderCallGuard guard = new ProviderCallGuard(properties, store);
        assertThat(guard.call("QR", () -> "ok").value()).isEqualTo("ok");
        assertThatThrownBy(() -> guard.call("DIGILOCKER", () -> {
            throw new IllegalStateException("down");
        })).isInstanceOfSatisfying(ProviderUnavailableException.class,
                e -> assertThat(e.getMessage()).contains("down"));
    }
}
