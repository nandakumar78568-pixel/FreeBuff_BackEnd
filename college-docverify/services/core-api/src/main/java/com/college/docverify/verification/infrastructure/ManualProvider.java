package com.college.docverify.verification.infrastructure;

import com.college.docverify.common.model.DocumentType;
import com.college.docverify.verification.domain.VerificationContext;
import com.college.docverify.verification.domain.VerificationProvider;
import com.college.docverify.verification.domain.VerificationResult;
import com.college.docverify.verification.domain.VerificationStatus;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Fallback for documents with no automatic source (photo, signature) or no provider at all. */
@Component
@Order(1000)
class ManualProvider implements VerificationProvider {

    static final String NAME = "MANUAL";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public boolean supports(DocumentType type) {
        return type == DocumentType.PHOTO || type == DocumentType.SIGNATURE;
    }

    @Override
    public VerificationResult verify(VerificationContext context) {
        return VerificationResult.of(VerificationStatus.MANUAL_REVIEW_REQUIRED, null,
                "No automatic source for " + context.documentType() + "; send to the manual confirmation queue.");
    }
}
