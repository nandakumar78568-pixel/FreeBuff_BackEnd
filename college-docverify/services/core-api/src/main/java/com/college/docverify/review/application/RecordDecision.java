package com.college.docverify.review.application;

import com.college.docverify.admission.application.ApplicationLookup;
import com.college.docverify.admission.application.ApplicationWorkflow;
import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import com.college.docverify.review.domain.Decision;
import com.college.docverify.review.domain.DecisionOutcome;
import com.college.docverify.review.domain.DecisionRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * POST /applications/{id}/decisions. Only a human decides. A reason is always required.
 * A verifier may only request a correction; approve and reject belong to an admission officer.
 */
@Service
public class RecordDecision {

    private final DecisionRepository decisions;
    private final ApplicationLookup applications;
    private final ApplicationWorkflow workflow;
    private final AuditRecorder audit;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public RecordDecision(DecisionRepository decisions, ApplicationLookup applications, ApplicationWorkflow workflow,
            AuditRecorder audit, ApplicationEventPublisher events, Clock clock) {
        this.decisions = decisions;
        this.applications = applications;
        this.workflow = workflow;
        this.audit = audit;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public DecisionView execute(CurrentUser me, UUID applicationId, DecisionOutcome outcome, String reason,
            Instant correctionDeadline) {
        if (me.is(Role.VERIFIER)) {
            if (outcome != DecisionOutcome.REQUEST_CORRECTION) {
                throw DocVerifyException.forbidden("Only an admission officer can approve or reject an application.");
            }
        } else if (!me.is(Role.ADMISSION_OFFICER)) {
            throw DocVerifyException.forbidden("Only a verifier or admission officer can decide a review.");
        }
        if (reason == null || reason.isBlank()) {
            throw DocVerifyException.badRequest("reason-required", "Reason required",
                    "Write the reason for the decision.");
        }
        String trimmedReason = reason.trim();
        Instant now = clock.instant();
        Instant deadline = null;
        if (outcome == DecisionOutcome.REQUEST_CORRECTION) {
            if (correctionDeadline == null || !correctionDeadline.isAfter(now)) {
                throw DocVerifyException.businessRule("deadline-required", "Deadline required",
                        "A correction request needs a deadline in the future.");
            }
            deadline = correctionDeadline;
        }
        applications.requireReadable(me, applicationId);

        Decision saved = decisions.save(Decision.of(applicationId, me.id(), outcome, trimmedReason, deadline, now));
        workflow.applyDecision(me, applicationId, outcome.name(), deadline);
        audit.record(me, "DECISION_RECORDED", "APPLICATION", applicationId,
                "decision=" + saved.getId() + " outcome=" + outcome + " reason=" + trimmedReason
                        + (deadline == null ? "" : " deadline=" + deadline));
        events.publishEvent(new DecisionRecordedEvent(applicationId, saved.getId(), outcome.name(), trimmedReason,
                deadline, me.id()));
        return DecisionView.from(saved);
    }
}
