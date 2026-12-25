package com.college.docverify.verification.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import com.college.docverify.documents.application.DocumentAnalysis;
import com.college.docverify.verification.domain.VerificationRequest;
import com.college.docverify.verification.domain.VerificationRequestRepository;
import com.college.docverify.verification.domain.VerificationStatus;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** PATCH /verification-requests/{id}: a reviewer closes a manual queue item with a final status and a note. */
@Service
public class ResolveManualVerification {

    private final VerificationRequestRepository requests;
    private final DocumentAnalysis documents;
    private final AuditRecorder audit;
    private final Clock clock;

    public ResolveManualVerification(VerificationRequestRepository requests, DocumentAnalysis documents,
            AuditRecorder audit, Clock clock) {
        this.requests = requests;
        this.documents = documents;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public VerificationRequestView execute(CurrentUser me, UUID requestId, VerificationStatus outcome, String note) {
        if (!me.is(Role.VERIFIER) && !me.is(Role.ADMISSION_OFFICER)) {
            throw DocVerifyException.forbidden("Only a verifier or admission officer can resolve a manual check.");
        }
        if (note == null || note.isBlank()) {
            throw DocVerifyException.badRequest("note-required", "Note required",
                    "Write a short note for the manual check.");
        }
        VerificationRequest request = requests.findById(requestId)
                .orElseThrow(() -> DocVerifyException.notFound("Verification request not found."));
        request.resolveManually(me.id(), outcome, note.trim(), clock.instant());
        VerificationRequest saved = requests.save(request);
        documents.updateStatus(saved.getDocumentId(), outcome.name());
        audit.record(me, "MANUAL_VERIFICATION_RESOLVED", "DOCUMENT", saved.getDocumentId(),
                "request=" + saved.getId() + " status=" + outcome + " note=" + note.trim());
        return VerificationRequestView.from(saved);
    }
}
