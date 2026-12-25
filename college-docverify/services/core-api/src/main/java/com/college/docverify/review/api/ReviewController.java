package com.college.docverify.review.api;

import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.paging.PageParams;
import com.college.docverify.common.paging.PageResult;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.review.application.AssignReview;
import com.college.docverify.review.application.DecisionQueries;
import com.college.docverify.review.application.DecisionView;
import com.college.docverify.review.application.RecordDecision;
import com.college.docverify.review.application.ReviewQueueQueries;
import com.college.docverify.review.domain.DecisionOutcome;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The staff review workspace API: queue, assignment and human decisions. */
@RestController
@RequestMapping("/api/v1")
public class ReviewController {

    private final ReviewQueueQueries queue;
    private final AssignReview assignReview;
    private final RecordDecision recordDecision;
    private final DecisionQueries decisions;

    public ReviewController(ReviewQueueQueries queue, AssignReview assignReview, RecordDecision recordDecision,
            DecisionQueries decisions) {
        this.queue = queue;
        this.assignReview = assignReview;
        this.recordDecision = recordDecision;
        this.decisions = decisions;
    }

    /** Waiting cases, priority first. Filters: assignee=me|unassigned|<userId>, status=... */
    @GetMapping("/review-queue")
    @PreAuthorize("hasAnyRole('VERIFIER','ADMISSION_OFFICER')")
    public PageResult<ReviewQueueQueries.QueueItemView> reviewQueue(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String assignee, @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return queue.list(CurrentUser.from(jwt), assignee, status, PageParams.of(page, size));
    }

    /** Assign or reassign a waiting case to a reviewer. A verifier can only take a case for themselves. */
    @PostMapping("/applications/{applicationId}/assignments")
    @PreAuthorize("hasAnyRole('VERIFIER','ADMISSION_OFFICER')")
    public AssignReview.AssignmentView assign(@AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID applicationId, @Valid @RequestBody AssignmentRequest body) {
        return assignReview.execute(CurrentUser.from(jwt), applicationId, body.reviewerId());
    }

    /** A human decision: approve, request correction (with deadline) or reject. Reason is required. */
    @PostMapping("/applications/{applicationId}/decisions")
    @PreAuthorize("hasAnyRole('VERIFIER','ADMISSION_OFFICER')")
    public ResponseEntity<DecisionView> decide(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID applicationId,
            @Valid @RequestBody DecisionRequest body) {
        DecisionOutcome outcome;
        try {
            outcome = DecisionOutcome.valueOf(body.outcome());
        } catch (IllegalArgumentException e) {
            throw DocVerifyException.badRequest("invalid-decision", "Invalid decision",
                    "Use APPROVE, REQUEST_CORRECTION or REJECT.");
        }
        DecisionView view = recordDecision.execute(CurrentUser.from(jwt), applicationId, outcome, body.reason(),
                body.correctionDeadline());
        return ResponseEntity.created(URI.create("/api/v1/applications/" + applicationId + "/decisions"))
                .body(view);
    }

    /** The decision history of an application. Applicants can read their own. */
    @GetMapping("/applications/{applicationId}/decisions")
    @PreAuthorize("hasAnyRole('APPLICANT','VERIFIER','ADMISSION_OFFICER')")
    public List<DecisionView> history(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID applicationId) {
        return decisions.list(CurrentUser.from(jwt), applicationId);
    }
}
