package com.college.docverify.review.application;

import com.college.docverify.admission.application.ApplicationView;
import com.college.docverify.admission.application.ApplicationWorkflow;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.identity.application.UserDirectory;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** POST /applications/{id}/assignments: put a case on a named reviewer. */
@Service
public class AssignReview {

    /** The result of an assignment: which case, which reviewer and the status after the change. */
    public record AssignmentView(UUID applicationId, UUID reviewerId, String reviewerName, Instant assignedAt,
            String status) {
    }

    private final ApplicationWorkflow workflow;
    private final UserDirectory users;

    public AssignReview(ApplicationWorkflow workflow, UserDirectory users) {
        this.workflow = workflow;
        this.users = users;
    }

    @Transactional
    public AssignmentView execute(CurrentUser me, UUID applicationId, UUID reviewerId) {
        ApplicationView view = workflow.assign(me, applicationId, reviewerId);
        UserDirectory.UserContact reviewer = users.contact(reviewerId);
        return new AssignmentView(view.id(), reviewerId, reviewer.name(), view.assignedAt(), view.statusName());
    }
}
