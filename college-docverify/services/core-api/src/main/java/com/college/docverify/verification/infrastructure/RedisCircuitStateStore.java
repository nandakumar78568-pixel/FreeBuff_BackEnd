package com.college.docverify.verification.infrastructure;

import com.college.docverify.verification.domain.CircuitStateStore;
import io.lettuce.core.ClientOptions;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisException;
import io.lettuce.core.SocketOptions;
import io.lettuce.core.api.sync.RedisCommands;
import java.time.Clock;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shared circuit state in Redis (free, open source), so several Core API instances see the
 * same open or closed circuit. Two short-lived keys per provider:
 *   docverify:circuit:{provider}:failures  -> failure counter (INCR)
 *   docverify:circuit:{provider}:open      -> present while the circuit is open (SETEX openSeconds)
 * When Redis is not reachable the store uses a local in-memory fallback, so a Redis outage
 * never blocks provider verification.
 */
class RedisCircuitStateStore implements CircuitStateStore {

    private static final Logger log = LoggerFactory.getLogger(RedisCircuitStateStore.class);
    private static final Duration TIMEOUT = Duration.ofSeconds(2);

    private final RedisClient client;
    private final VerificationProperties.Circuit circuit;
    private final InMemoryCircuitStateStore fallback;

    RedisCircuitStateStore(VerificationProperties properties, Clock clock, String redisUrl) {
        this.circuit = properties.circuit();
        this.fallback = new InMemoryCircuitStateStore(properties, clock);
        this.client = RedisClient.create(redisUrl);
        this.client.setOptions(ClientOptions.builder()
                .socketOptions(SocketOptions.builder().connectTimeout(TIMEOUT).build())
                .build());
    }

    @Override
    public boolean isOpen(String provider) {
        try (var connection = client.connect()) {
            return connection.sync().exists(openKey(provider)) > 0;
        } catch (RedisException e) {
            warn(e);
            return fallback.isOpen(provider);
        }
    }

    @Override
    public boolean recordFailure(String provider) {
        try (var connection = client.connect()) {
            RedisCommands<String, String> commands = connection.sync();
            Long failures = commands.incr(failuresKey(provider));
            if (failures != null && failures >= circuit.failureThreshold()) {
                commands.setex(openKey(provider), circuit.openSeconds(), "1");
                return true;
            }
            return false;
        } catch (RedisException e) {
            warn(e);
            return fallback.recordFailure(provider);
        }
    }

    @Override
    public void recordSuccess(String provider) {
        try (var connection = client.connect()) {
            connection.sync().del(failuresKey(provider), openKey(provider));
        } catch (RedisException e) {
            warn(e);
            fallback.recordSuccess(provider);
        }
    }

    private static String failuresKey(String provider) {
        return "docverify:circuit:" + provider + ":failures";
    }

    private static String openKey(String provider) {
        return "docverify:circuit:" + provider + ":open";
    }

    private void warn(RedisException e) {
        log.warn("Shared circuit store (Redis) is not reachable ({}); using local circuit state.",
                e.getMessage());
    }
}
