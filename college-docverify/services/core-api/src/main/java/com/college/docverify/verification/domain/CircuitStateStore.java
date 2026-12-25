package com.college.docverify.verification.domain;

/**
 * Circuit breaker state for calls to external providers, one circuit per provider name.
 * Implemented locally (in memory) or in Redis, so several API instances share the same state.
 */
public interface CircuitStateStore {

    /** True when the circuit of this provider is open and calls must fail fast. */
    boolean isOpen(String provider);

    /** Records one failed call. Returns true when the circuit is now open (or was reopened by a failed trial). */
    boolean recordFailure(String provider);

    /** Records a successful call: closes the circuit and clears the failure count. */
    void recordSuccess(String provider);
}
