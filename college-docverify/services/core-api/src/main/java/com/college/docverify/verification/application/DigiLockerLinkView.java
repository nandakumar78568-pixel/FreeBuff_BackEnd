package com.college.docverify.verification.application;

import java.time.Instant;
import java.util.UUID;

/** Answer to POST /api/v1/digilocker/links: open the DigiLocker consent page at authorizeUrl. */
public record DigiLockerLinkView(UUID id, String authorizeUrl, Instant expiresAt) {
}
