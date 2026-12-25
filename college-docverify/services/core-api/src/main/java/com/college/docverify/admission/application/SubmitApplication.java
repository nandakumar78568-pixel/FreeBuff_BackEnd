package com.college.docverify.admission.application;

import com.college.docverify.admission.domain.Application;
import com.college.docverify.admission.domain.ApplicationRepository;
import com.college.docverify.admission.domain.ApplicationStatus;
import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.checklist.application.ChecklistQueries;
import com.college.docverify.checklist.application.ChecklistRequirements;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.model.DocumentType;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.documents.application.DocumentQueries;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * POST /applications/{id}/submissions: checks the form and the required documents, then moves the application
 * to SUBMITTED. Part 3 adds the ApplicationSubmitted event that starts the verification pipeline.
 */
@Service
public class SubmitApplication {

    private final ApplicationRepository applications;
    private final ChecklistQueries checklists;
    private final DocumentQueries documents;
    private final AuditRecorder audit;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public SubmitApplication(ApplicationRepository applications, ChecklistQueries checklists,
            DocumentQueries documents, AuditRecorder audit, ApplicationEventPublisher events, Clock clock) {
        this.applications = applications;
        this.checklists = checklists;
        this.documents = documents;
        this.audit = audit;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public ApplicationView execute(CurrentUser me, UUID id) {
        Application application = ApplicationAccess.loadOwned(applications, me, id);
        ApplicationStatus before = application.getStatus();
        application.submit(clock.instant());      // 409 wrong state, 422 incomplete form (rolled back if a later check fails)

        ChecklistRequirements requirements = checklists.requirementsFor(application.getCategory().getId());
        Set<DocumentType> present = documents.presentTypes(application.getId());
        List<DocVerifyException.FieldError> missing = requirements.required().stream()
                .filter(type -> !present.contains(type))
                .map(type -> new DocVerifyException.FieldError(type.name(), "is required"))
                .toList();
        if (!missing.isEmpty()) {
            throw DocVerifyException.businessRule("documents-missing", "Required documents are missing",
                    "Upload every required document before submitting.").withErrors(missing);
        }
        application.pinChecklist(requirements.checklistId());

        Application saved = applications.save(application);
        audit.record(me, "APPLICATION_SUBMITTED", "APPLICATION", saved.getId(),
                "from=" + before + " checklistVersion=" + requirements.version());
        // Resubmission after a correction request: the correction deadline no longer applies.
        // It is cleared inside Application.submit; the new checklist gets pinned the same way.
        // The validation pipeline listens AFTER_COMMIT (see ValidationTriggerListener).
        events.publishEvent(new ApplicationSubmittedEvent(saved.getId()));
        return ApplicationView.from(saved);
    }
}