package com.college.docverify.review.application;

import com.college.docverify.admission.application.ApplicationView;
import com.college.docverify.admission.application.ApplicationWorkflow;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.paging.PageParams;
import com.college.docverify.common.paging.PageResult;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import com.college.docverify.findings.application.FindingQueries;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * GET /review-queue: cases waiting for a human, flagged cases first (open HIGH findings), then
 * the oldest submission. A verifier or admission officer sees the whole queue.
 */
@Service
public class ReviewQueueQueries {

    /** One row of the review queue. */
    public record QueueItemView(UUID applicationId, String applicantName, String categoryCode, String categoryName,
            String status, Instant submittedAt, UUID assignedReviewerId, Instant assignedAt, int openFindings,
            int openHighFindings) {
    }

    private final ApplicationWorkflow workflow;
    private final FindingQueries findings;

    public ReviewQueueQueries(ApplicationWorkflow workflow, FindingQueries findings) {
        this.workflow = workflow;
        this.findings = findings;
    }

    @Transactional(readOnly = true)
    public PageResult<QueueItemView> list(CurrentUser me, String assignee, String status, PageParams page) {
        if (!me.is(Role.VERIFIER) && !me.is(Role.ADMISSION_OFFICER)) {
            throw DocVerifyException.forbidden("Only a verifier or admission officer can see the review queue.");
        }
        UUID assigneeId = null;
        boolean unassignedOnly = false;
        if (assignee != null && !assignee.isBlank() && !assignee.equalsIgnoreCase("all")) {
            if (assignee.equalsIgnoreCase("me")) {
                assigneeId = me.id();
            } else if (assignee.equalsIgnoreCase("unassigned")) {
                unassignedOnly = true;
            } else {
                try {
                    assigneeId = UUID.fromString(assignee);
                } catch (IllegalArgumentException e) {
                    throw DocVerifyException.badRequest("invalid-assignee", "Invalid assignee",
                            "Use assignee=me, assignee=unassigned, assignee=<userId> or leave it out.");
                }
            }
        }

        List<ApplicationView> candidates = workflow.queueCandidates(status, assigneeId, unassignedOnly);
        List<UUID> ids = candidates.stream().map(ApplicationView::id).toList();
        Map<UUID, FindingQueries.FindingCounts> counts = findings.openCounts(ids);

        List<QueueItemView> rows = new ArrayList<>();
        for (ApplicationView app : candidates) {
            FindingQueries.FindingCounts c = counts.getOrDefault(app.id(), new FindingQueries.FindingCounts(0, 0));
            rows.add(new QueueItemView(app.id(), app.applicantName(), app.categoryCode(), app.categoryName(),
                    app.statusName(), app.submittedAt(), app.assignedReviewerId(), app.assignedAt(), c.open(),
                    c.openHigh()));
        }
        rows.sort(Comparator.comparingInt(QueueItemView::openHighFindings).reversed()
                .thenComparing(Comparator.comparingInt(QueueItemView::openFindings).reversed())
                .thenComparing(QueueItemView::submittedAt, Comparator.nullsLast(Comparator.naturalOrder())));

        int size = page.size();
        int from = Math.min(page.page() * size, rows.size());
        int to = Math.min(from + size, rows.size());
        int totalPages = (rows.size() + size - 1) / size;
        return new PageResult<>(rows.subList(from, to), page.page(), size, rows.size(), totalPages);
    }
}
