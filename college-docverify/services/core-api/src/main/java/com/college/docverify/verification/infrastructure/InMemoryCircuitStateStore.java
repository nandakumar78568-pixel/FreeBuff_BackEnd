package com.college.docverify.verification.infrastructure;

import com.college.docverify.verification.domain.CircuitStateStore;
import java.time.Clock;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/** Per-process circuit state (default for dev and tests). Not shared between API instances. */
class InMemoryCircuitStateStore implements CircuitStateStore {

    private static final class State {
        int failures;
        Instant openUntil;
    }

    private final VerificationProperties.Circuit circuit;
    private final Clock clock;
    private final ConcurrentHashMap<String, State> states = new ConcurrentHashMap<>();

    InMemoryCircuitStateStore(VerificationProperties properties, Clock clock) {
        this.circuit = properties.circuit();
        this.clock = clock;
    }

    @Override
    public boolean isOpen(String provider) {
        State state = states.computeIfAbsent(provider, k -> new State());
        synchronized (state) {
            return state.openUntil != null && clock.instant().isBefore(state.openUntil);
        }
    }

    @Override
    public boolean recordFailure(String provider) {
        State state = states.computeIfAbsent(provider, k -> new State());
        synchronized (state) {
            state.failures++;
            if (state.failures >= circuit.failureThreshold()) {
                state.openUntil = clock.instant().plusSeconds(circuit.openSeconds());
                return true;
            }
            return false;
        }
    }

    @Override
    public void recordSuccess(String provider) {
        State state = states.computeIfAbsent(provider, k -> new State());
        synchronized (state) {
            state.failures = 0;
            state.openUntil = null;
        }
    }
}
