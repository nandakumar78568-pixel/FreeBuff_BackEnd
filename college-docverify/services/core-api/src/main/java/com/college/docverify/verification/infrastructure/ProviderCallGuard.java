package com.college.docverify.verification.infrastructure;

import com.college.docverify.verification.domain.CircuitStateStore;
import com.college.docverify.verification.domain.ProviderUnavailableException;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Retry and circuit breaker for calls to external sources, one circuit per provider name.
 * A call is retried up to maxAttempts with a growing wait. After failureThreshold consecutive
 * failed calls the circuit opens for openSeconds: calls fail at once (SOURCE_UNAVAILABLE) and
 * the external service gets time to recover. After the cooldown one trial call is allowed.
 * The circuit state lives in a CircuitStateStore (local or shared in Redis).
 */
@Component
public class ProviderCallGuard {

    private static final Logger log = LoggerFactory.getLogger(ProviderCallGuard.class);

    /** A value returned by the action and how many attempts it took. */
    public record Attempted<T>(T value, int attempts) {
    }

    private final VerificationProperties properties;
    private final CircuitStateStore store;

    public ProviderCallGuard(VerificationProperties properties, CircuitStateStore store) {
        this.properties = properties;
        this.store = store;
    }

    public <T> Attempted<T> call(String provider, Supplier<T> action) {
        VerificationProperties.Retry retry = properties.retry();
        int attempts = 0;
        String lastError = null;
        for (int attempt = 1; attempt <= retry.maxAttempts(); attempt++) {
            if (store.isOpen(provider)) {
                throw new ProviderUnavailableException("Circuit for " + provider + " is open", attempts);
            }
            attempts++;
            try {
                T value = action.get();
                store.recordSuccess(provider);
                return new Attempted<>(value, attempts);
            } catch (RuntimeException e) {
                lastError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                boolean opened = store.recordFailure(provider);
                if (opened || attempt == retry.maxAttempts()) {
                    break;
                }
                log.debug("{} call failed (attempt {}): {}", provider, attempt, lastError);
                sleep(retry.backoffMs() * attempt, attempts);
            }
        }
        throw new ProviderUnavailableException(
                lastError + " (after " + attempts + " attempt(s))", attempts);
    }

    private static void sleep(long millis, int attempts) {
        if (millis <= 0) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProviderUnavailableException("Call interrupted", attempts);
        }
    }
}
