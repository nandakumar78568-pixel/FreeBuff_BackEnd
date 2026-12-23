package com.college.docverify.admission.application;

import com.college.docverify.admission.domain.Application;
import com.college.docverify.admission.domain.ApplicationRepository;
import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UpdateApplicationForm {

    private final ApplicationRepository applications;
    private final AuditRecorder audit;
    private final Clock clock;

    public UpdateApplicationForm(ApplicationRepository applications, AuditRecorder audit, Clock clock) {
        this.applications = applications;
        this.audit = audit;
        this.clock = clock;
    }

    /** expectedVersion comes from the If-Match header; a stale version means someone else changed it (412). */
    @Transactional
    public ApplicationView execute(CurrentUser me, UUID id, long expectedVersion, FormChanges changes) {
        Application application = ApplicationAccess.loadOwned(applications, me, id);
        if (application.getVersion() != expectedVersion) {
            throw DocVerifyException.preconditionFailed("The application changed since you loaded it (current version "
                    + application.getVersion() + "). Reload it and try again.");
        }
        application.updateForm(changes.applicantName(), changes.dateOfBirth(), changes.parentName(), clock.instant());
        Application saved = applications.save(application);
        audit.record(me, "APPLICATION_UPDATED", "APPLICATION", saved.getId(), "fields=" + changes.changedFieldNames());
        return ApplicationView.from(saved);
    }
}
