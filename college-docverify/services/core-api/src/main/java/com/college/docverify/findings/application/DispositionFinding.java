package com.college.docverify.findings.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import com.college.docverify.findings.domain.Finding;
import com.college.docverify.findings.domain.FindingRepository;
import com.college.docverify.findings.domain.FindingStatus;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** PATCH /findings/{id}: a reviewer confirms or dismisses a finding. A comment is required. */
@Service
public class DispositionFinding {

    private final FindingRepository findings;
    private final AuditRecorder audit;
    private final Clock clock;

    public DispositionFinding(FindingRepository findings, AuditRecorder audit, Clock clock) {
        this.findings = findings;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public FindingView execute(CurrentUser me, UUID findingId, FindingStatus disposition, String comment) {
        if (!me.is(Role.VERIFIER)) {
            throw DocVerifyException.forbidden("Only a verifier can confirm or dismiss a finding.");
        }
        if (comment == null || comment.isBlank()) {
            throw DocVerifyException.badRequest("comment-required", "Comment required",
                    "Give a short reason when you confirm or dismiss a finding.");
        }
        Finding finding = findings.findById(findingId)
                .orElseThrow(() -> DocVerifyException.notFound("Finding not found."));
        finding.dispose(disposition, me.id(), comment.trim(), clock.instant());
        Finding saved = findings.save(finding);
        audit.record(me, "FINDING_DISPOSITIONED", "FINDING", saved.getId(),
                "status=" + saved.getStatus() + " comment=" + comment.trim());
        return FindingViews.from(saved);
    }
}
