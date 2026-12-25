package com.college.docverify.verification.application;

import java.util.UUID;

/** Published when a verification request is created. The runner listens after commit. */
public record VerificationRequestedEvent(UUID requestId) {
}
