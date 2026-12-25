package com.college.docverify.verification.domain;

import com.college.docverify.common.model.DocumentType;

/**
 * Port for an issuing source. Every provider (DigiLocker, QR, manual) returns the same
 * VerificationResult, so the rest of the system does not care which source was asked.
 */
public interface VerificationProvider {

    /** Short name stored on the request: DIGILOCKER, QR or MANUAL. */
    String name();

    boolean supports(DocumentType type);

    VerificationResult verify(VerificationContext context);
}
