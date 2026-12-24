package com.college.docverify.admission.application;

import com.college.docverify.admission.domain.AdmissionCategory;
import com.college.docverify.admission.domain.AdmissionCategoryRepository;
import com.college.docverify.admission.domain.Application;
import com.college.docverify.admission.domain.ApplicationRepository;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What other modules (documents, checklist) may ask the admission module. */
@Service
@Transactional(readOnly = true)
public class ApplicationLookup {

    private final ApplicationRepository applications;
    private final AdmissionCategoryRepository categories;

    public ApplicationLookup(ApplicationRepository applications, AdmissionCategoryRepository categories) {
        this.applications = applications;
        this.categories = categories;
    }

    /** The applicant who owns it, or a verifier or officer. Anyone else gets 404 or 403. */
    public void requireReadable(CurrentUser me, UUID applicationId) {
        ApplicationAccess.loadReadable(applications, me, applicationId);
    }

    /** Only the owner, and only while the application is DRAFT or CORRECTION_REQUESTED. */
    public void requireEditableByOwner(CurrentUser me, UUID applicationId) {
        Application application = ApplicationAccess.loadOwned(applications, me, applicationId);
        if (!application.getStatus().isEditable()) {
            throw DocVerifyException.conflict("application-not-editable", "Application cannot be changed",
                    "Documents can only be changed in DRAFT or CORRECTION_REQUESTED, not in "
                            + application.getStatus() + ".");
        }
    }

    public boolean categoryIsActive(UUID categoryId) {
        return categories.findById(categoryId).filter(AdmissionCategory::isActive).isPresent();
    }
}