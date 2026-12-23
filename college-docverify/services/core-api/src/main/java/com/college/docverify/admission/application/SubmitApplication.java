package com.college.docverify.admission.application;

import com.college.docverify.admission.domain.Application;
import com.college.docverify.admission.domain.ApplicationRepository;
import com.college.docverify.admission.domain.ApplicationStatus;
import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.security.CurrentUser;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * POST /applications/{id}/submissions. For now this checks the form and moves the application to SUBMITTED.
 * Next slice: also check the required documents, then publish an ApplicationSubmitted event that starts the pipeline.
 */
@Service
public class SubmitApplication {

    private final ApplicationRepository applications;
    private final AuditRecorder audit;
    private final Clock clock;

    public SubmitApplication(ApplicationRepository applications, AuditRecorder audit, Clock clock) {
        this.applications = applications;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public ApplicationView execute(CurrentUser me, UUID id) {
        Application application = ApplicationAccess.loadOwned(applications, me, id);
        ApplicationStatus before = application.getStatus();
        application.submit(clock.instant());
        Application saved = applications.save(application);
        audit.record(me, "APPLICATION_SUBMITTED", "APPLICATION", saved.getId(), "from=" + before);
        return ApplicationView.from(saved);
    }
}
