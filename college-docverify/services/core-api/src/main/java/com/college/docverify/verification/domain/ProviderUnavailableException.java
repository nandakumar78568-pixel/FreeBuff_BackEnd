package com.college.docverify.verification.domain;

/** A provider call failed (timeout, 5xx, open circuit). Carries how many attempts were made. */
public class ProviderUnavailableException extends RuntimeException {

    private final int attempts;

    public ProviderUnavailableException(String message, int attempts) {
        super(message);
        this.attempts = attempts;
    }

    public int attempts() {
        return attempts;
    }
}
