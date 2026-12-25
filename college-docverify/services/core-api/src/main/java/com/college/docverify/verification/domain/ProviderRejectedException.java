package com.college.docverify.verification.domain;

/** A definite 4xx answer from an external source. No retry and no circuit trip. */
public class ProviderRejectedException extends RuntimeException {

    public ProviderRejectedException(String message) {
        super(message);
    }
}
