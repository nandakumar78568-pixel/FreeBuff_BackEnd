package com.college.docverify.admission.application;

import com.college.docverify.admission.domain.Application;
import com.college.docverify.admission.domain.ApplicationRepository;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import java.util.UUID;

/**
 * Object-level checks: knowing an ID is not enough. An applicant who asks for someone else's
 * application gets 404, the same as for an ID that does not exist.
 */
final class ApplicationAccess {

    private ApplicationAccess() {
    }

    static Application loadReadable(ApplicationRepository applications, CurrentUser me, UUID id) {
        Application application = applications.findById(id)
                .orElseThrow(() -> DocVerifyException.notFound("Application not found."));
        switch (me.role()) {
            case APPLICANT -> {
                if (!application.isOwnedBy(me.id())) {
                    throw DocVerifyException.notFound("Application not found.");
                }
            }
            case VERIFIER, ADMISSION_OFFICER -> {
                // Until the review module adds assignment, every verifier and officer can read every application.
            }
            default -> throw DocVerifyException.forbidden("Your role cannot read applications.");
        }
        return application;
    }

    /** Only the applicant who owns the application may change it. */
    static Application loadOwned(ApplicationRepository applications, CurrentUser me, UUID id) {
        if (!me.is(Role.APPLICANT)) {
            throw DocVerifyException.forbidden("Only the applicant can change this application.");
        }
        return loadReadable(applications, me, id);
    }
}
