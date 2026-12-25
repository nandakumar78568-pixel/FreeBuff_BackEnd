package com.college.docverify.verification.domain;

import com.college.docverify.common.model.DocumentType;
import java.util.Map;
import java.util.UUID;

/** What a provider needs to verify one document. It never sees entities or controllers. */
public record VerificationContext(UUID requestId, UUID documentId, UUID applicationId, UUID applicantId,
        DocumentType documentType, UUID versionId, String mime, String sha256, boolean digiLockerConsent,
        Map<String, String> extractedFields) {
}
