package com.college.docverify.admission.application;

import com.college.docverify.admission.domain.Application;
import com.college.docverify.admission.domain.ApplicationRepository;
import com.college.docverify.admission.domain.ApplicationStatus;
import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import com.college.docverify.identity.application.UserDirectory;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Status moves after submission and the review queue view of applications.
 * Other modules (validation, review) come here; they never touch the Application entity.
 */
@Service
public class ApplicationWorkflow {

    private final ApplicationRepository applications;
    private final UserDirectory users;
    private final AuditRecorder audit;
    private final Clock clock;

    public ApplicationWorkflow(ApplicationRepository applications, UserDirectory users, AuditRecorder audit,
            Clock clock) {
        this.applications = applications;
        this.users = users;
        this.audit = audit;
        this.clock = clock;
    }

    /** The validation pipeline starts: SUBMITTED -> PROCESSING. Any other state is left alone. */
    @Transactional
    public ApplicationView beginProcessing(UUID applicationId) {
        Application application = load(applicationId);
        if (application.getStatus() == ApplicationStatus.SUBMITTED) {
            application.startProcessing(clock.instant());
            applications.save(application);
        }
        return ApplicationView.from(application);
    }

    /** The analysis results are in: SUBMITTED/PROCESSING -> UNDER_REVIEW. A decided case is not touched. */
    @Transactional
    public ApplicationView beginReview(UUID applicationId) {
        Application application = load(applicationId);
        ApplicationStatus before = application.getStatus();
        if (before == ApplicationStatus.SUBMITTED) {
            application.startProcessing(clock.instant());
        }
        if (application.getStatus() == ApplicationStatus.PROCESSING) {
            application.startReview(clock.instant());
            applications.save(application);
            if (before == ApplicationStatus.SUBMITTED) {
                audit.record(null, "APPLICATION_STATUS_CHANGED", "APPLICATION", applicationId,
                        "from=SUBMITTED to=UNDER_REVIEW");
            } else {
                audit.record(null, "APPLICATION_STATUS_CHANGED", "APPLICATION", applicationId,
                        "from=" + before + " to=UNDER_REVIEW");
            }
        }
        return ApplicationView.from(application);
    }

    /**
     * Assignment: a verifier can take a case for themselves; an admission officer can assign any
     * active verifier or admission officer (and so can reassign).
     */
    @Transactional
    public ApplicationView assign(CurrentUser me, UUID applicationId, UUID reviewerId) {
        if (!me.is(Role.VERIFIER) && !me.is(Role.ADMISSION_OFFICER)) {
            throw DocVerifyException.forbidden("Only a verifier or admission officer can assign cases.");
        }
        if (me.is(Role.VERIFIER) && !me.id().equals(reviewerId)) {
            throw DocVerifyException.forbidden("A verifier can only assign a case to themselves.");
        }
        UserDirectory.UserContact reviewer = users.requireReviewer(reviewerId);
        Application application = load(applicationId);
        Instant now = clock.instant();
        application.assignReviewer(reviewerId, now);
        Application saved = applications.save(application);
        audit.record(me, "APPLICATION_ASSIGNED", "APPLICATION", saved.getId(),
                "reviewer=" + reviewerId + " status=" + saved.getStatus());
        return ApplicationView.from(saved);
    }

    /**
     * Applies a human decision through the state machine. Called by the review module inside its
     * transaction. Outcome is APPROVE, REQUEST_CORRECTION or REJECT.
     */
    @Transactional
    public ApplicationView applyDecision(CurrentUser actor, UUID applicationId, String outcome,
            Instant correctionDeadline) {
        ApplicationStatus target = switch (outcome == null ? "" : outcome) {
            case "APPROVE" -> ApplicationStatus.APPROVED;
            case "REQUEST_CORRECTION" -> ApplicationStatus.CORRECTION_REQUESTED;
            case "REJECT" -> ApplicationStatus.REJECTED;
            default -> throw DocVerifyException.badRequest("invalid-decision", "Invalid decision",
                    "Use APPROVE, REQUEST_CORRECTION or REJECT.");
        };
        Application application = load(applicationId);
        ApplicationStatus before = application.getStatus();
        application.decide(target, correctionDeadline, clock.instant());
        Application saved = applications.save(application);
        audit.record(actor, "APPLICATION_STATUS_CHANGED", "APPLICATION", saved.getId(),
                "from=" + before + " to=" + saved.getStatus());
        return ApplicationView.from(saved);
    }

    /** Queue candidates, oldest first. review.application adds finding counts and sorts by priority. */
    @Transactional(readOnly = true)
    public java.util.List<ApplicationView> queueCandidates(String statusName, UUID assigneeId,
            boolean unassignedOnly) {
        ApplicationStatus status = null;
        if (statusName != null && !statusName.isBlank()) {
            try {
                status = ApplicationStatus.valueOf(statusName);
            } catch (IllegalArgumentException e) {
                throw DocVerifyException.badRequest("invalid-status", "Invalid status",
                        "Use SUBMITTED, PROCESSING or UNDER_REVIEW.");
            }
            if (!status.canTransitionTo(ApplicationStatus.PROCESSING)
                    && status != ApplicationStatus.PROCESSING && status != ApplicationStatus.UNDER_REVIEW) {
                throw DocVerifyException.badRequest("invalid-status", "Invalid status",
                        "The review queue only holds SUBMITTED, PROCESSING and UNDER_REVIEW cases.");
            }
        }
        java.util.List<ApplicationStatus> statuses = status != null ? java.util.List.of(status)
                : java.util.List.of(ApplicationStatus.SUBMITTED, ApplicationStatus.PROCESSING,
                        ApplicationStatus.UNDER_REVIEW);
        return applications.findQueue(statuses, assigneeId, unassignedOnly).stream()
                .map(ApplicationView::from)
                .toList();
    }

    private Application load(UUID applicationId) {
        return applications.findById(applicationId)
                .orElseThrow(() -> DocVerifyException.notFound("Application not found."));
    }
}
