package com.college.docverify.review.application;

import com.college.docverify.admission.application.ApplicationLookup;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.review.domain.DecisionRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** GET /applications/{id}/decisions: the decision history of one application, newest first. */
@Service
public class DecisionQueries {

    private final DecisionRepository decisions;
    private final ApplicationLookup applications;

    public DecisionQueries(DecisionRepository decisions, ApplicationLookup applications) {
        this.decisions = decisions;
        this.applications = applications;
    }

    @Transactional(readOnly = true)
    public List<DecisionView> list(CurrentUser me, UUID applicationId) {
        applications.requireReadable(me, applicationId);
        return decisions.findByApplication(applicationId).stream().map(DecisionView::from).toList();
    }
}
