package com.college.docverify.verification.application;

import com.college.docverify.admission.application.ApplicationLookup;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.paging.PageParams;
import com.college.docverify.common.paging.PageResult;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import com.college.docverify.verification.domain.VerificationRequest;
import com.college.docverify.verification.domain.VerificationRequestRepository;
import com.college.docverify.verification.domain.VerificationStatus;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read side: one request, or the list that serves as the manual queue (?status=MANUAL_REVIEW_REQUIRED). */
@Service
public class VerificationQueries {

    private final VerificationRequestRepository requests;
    private final ApplicationLookup applications;

    public VerificationQueries(VerificationRequestRepository requests, ApplicationLookup applications) {
        this.requests = requests;
        this.applications = applications;
    }

    @Transactional(readOnly = true)
    public VerificationRequestView get(CurrentUser me, UUID requestId) {
        VerificationRequest request = requests.findById(requestId)
                .orElseThrow(() -> DocVerifyException.notFound("Verification request not found."));
        applications.requireReadable(me, request.getApplicationId());
        return VerificationRequestView.from(request);
    }

    @Transactional(readOnly = true)
    public PageResult<VerificationRequestView> search(CurrentUser me, String status, int page, int size) {
        if (!me.is(Role.VERIFIER) && !me.is(Role.ADMISSION_OFFICER)) {
            throw DocVerifyException.forbidden("Only a verifier or admission officer can list verification requests.");
        }
        VerificationStatus filter = null;
        if (status != null && !status.isBlank() && !status.equalsIgnoreCase("ALL")) {
            try {
                filter = VerificationStatus.valueOf(status);
            } catch (IllegalArgumentException e) {
                throw DocVerifyException.badRequest("invalid-status", "Invalid status",
                        "Use PENDING, VERIFIED, MISMATCH_DETECTED, EXPIRED, SOURCE_UNAVAILABLE, "
                                + "MANUAL_REVIEW_REQUIRED or ALL.");
            }
        }
        PageParams params = PageParams.of(page, size);
        return requests.search(filter, params.page(), params.size()).map(VerificationRequestView::from);
    }

    /** Request counts by status, for the dashboard. */
    @Transactional(readOnly = true)
    public VerificationStats stats() {
        return new VerificationStats(requests.countByStatus());
    }
}
