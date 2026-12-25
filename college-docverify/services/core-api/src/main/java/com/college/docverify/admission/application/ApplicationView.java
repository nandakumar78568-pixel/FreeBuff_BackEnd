package com.college.docverify.admission.application;

import com.college.docverify.admission.domain.Application;
import com.college.docverify.admission.domain.ApplicationStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Read model returned by the use cases (a DTO, never an entity). */
public record ApplicationView(UUID id, UUID applicantId, UUID categoryId, String categoryCode, String categoryName,
        int year, ApplicationStatus status, String applicantName, LocalDate dateOfBirth, String parentName,
        Instant submittedAt, Instant createdAt, Instant updatedAt, long version, UUID assignedReviewerId,
        Instant assignedAt, Instant correctionDeadline) {

    /** Status as a plain string, so other modules do not have to import the domain enum. */
    public String statusName() {
        return status == null ? null : status.name();
    }

    public static ApplicationView from(Application a) {
        return new ApplicationView(a.getId(), a.getApplicantId(), a.getCategory().getId(), a.getCategory().getCode(),
                a.getCategory().getName(), a.getAdmissionYear(), a.getStatus(), a.getApplicantName(),
                a.getDateOfBirth(), a.getParentName(), a.getSubmittedAt(), a.getCreatedAt(), a.getUpdatedAt(),
                a.getVersion(), a.getAssignedReviewerId(), a.getAssignedAt(), a.getCorrectionDeadline());
    }
}
