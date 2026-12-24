package com.college.docverify.admission.application;

import com.college.docverify.admission.domain.AdmissionCategory;
import com.college.docverify.admission.domain.AdmissionCategoryRepository;
import com.college.docverify.admission.domain.Application;
import com.college.docverify.admission.domain.ApplicationRepository;
import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.model.ConsentPurpose;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import com.college.docverify.consent.application.ConsentQueries;
import java.time.Clock;
import java.time.Year;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StartApplication {

    private final ApplicationRepository applications;
    private final AdmissionCategoryRepository categories;
    private final ConsentQueries consents;
    private final AuditRecorder audit;
    private final Clock clock;

    public StartApplication(ApplicationRepository applications, AdmissionCategoryRepository categories,
            ConsentQueries consents, AuditRecorder audit, Clock clock) {
        this.applications = applications;
        this.categories = categories;
        this.consents = consents;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public ApplicationView execute(CurrentUser me, UUID categoryId, int year) {
        if (!me.is(Role.APPLICANT)) {
            throw DocVerifyException.forbidden("Only applicants can start an application.");
        }
        if (!consents.hasActive(me.id(), ConsentPurpose.ADMISSION_PROCESSING)) {
            throw DocVerifyException.businessRule("consent-required", "Consent required",
                    "Accept the privacy notice for admission processing before you start an application.");
        }
        int thisYear = Year.now(clock).getValue();
        if (year < thisYear - 1 || year > thisYear + 1) {
            throw DocVerifyException.businessRule("invalid-admission-year", "Invalid admission year",
                    "The admission year must be " + (thisYear - 1) + ", " + thisYear + " or " + (thisYear + 1) + ".");
        }
        AdmissionCategory category = categories.findById(categoryId)
                .filter(AdmissionCategory::isActive)
                .orElseThrow(() -> DocVerifyException.notFound("Admission category not found."));
        if (applications.existsLive(me.id(), categoryId, year)) {
            throw DocVerifyException.conflict("application-exists", "Application already exists",
                    "You already have an application for " + category.getCode() + " " + year + ".");
        }

        Application saved = applications.save(Application.start(me.id(), category, year, clock.instant()));
        audit.record(me, "APPLICATION_STARTED", "APPLICATION", saved.getId(),
                "category=" + category.getCode() + " year=" + year);
        return ApplicationView.from(saved);
    }
}