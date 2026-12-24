package com.college.docverify.admission.domain;

import com.college.docverify.common.error.DocVerifyException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One admission application. The business rules live here, not in the controller. */
@Entity
@Table(name = "applications")
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID applicantId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false, updatable = false)
    private AdmissionCategory category;

    @Column(nullable = false, updatable = false)
    private int admissionYear;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ApplicationStatus status;

    // Form fields the cross-document checks will compare with the uploaded documents later.
    @Column(length = 120)
    private String applicantName;

    private LocalDate dateOfBirth;

    @Column(length = 120)
    private String parentName;

    private UUID checklistId;   // the version of the checklist that was current when the application was submitted

    private Instant submittedAt;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    /** Optimistic locking, and the value sent to clients as the ETag. */
    @Version
    private Long version;

    protected Application() {
    }

    public static Application start(UUID applicantId, AdmissionCategory category, int admissionYear, Instant now) {
        Application application = new Application();
        application.applicantId = applicantId;
        application.category = category;
        application.admissionYear = admissionYear;
        application.status = ApplicationStatus.DRAFT;
        application.createdAt = now;
        application.updatedAt = now;
        return application;
    }

    /** PATCH semantics: only fields that are not null are changed. */
    public void updateForm(String name, LocalDate dateOfBirth, String parentName, Instant now) {
        if (!status.isEditable()) {
            throw DocVerifyException.conflict("application-not-editable", "Application cannot be edited",
                    "The form can only be edited in DRAFT or CORRECTION_REQUESTED, not in " + status + ".");
        }
        if (name != null) {
            this.applicantName = name.trim();
        }
        if (dateOfBirth != null) {
            this.dateOfBirth = dateOfBirth;
        }
        if (parentName != null) {
            this.parentName = parentName.trim();
        }
        this.updatedAt = now;
    }

    /** DRAFT or CORRECTION_REQUESTED -> SUBMITTED, provided the form is complete. */
    public void submit(Instant now) {
        ApplicationStatus next = status.transitionTo(ApplicationStatus.SUBMITTED);   // 409 if not allowed
        List<DocVerifyException.FieldError> missing = missingFormFields();
        if (!missing.isEmpty()) {
            throw DocVerifyException.businessRule("application-incomplete", "Application form is incomplete",
                    "Fill in the missing fields before submitting.").withErrors(missing);
        }
        this.status = next;
        this.submittedAt = now;
        this.updatedAt = now;
    }
        /** Remembers which checklist version the submission was checked against. */
    public void pinChecklist(UUID checklistId) {
        this.checklistId = checklistId;
    }
    public boolean isOwnedBy(UUID userId) {
        return applicantId.equals(userId);
    }

    private List<DocVerifyException.FieldError> missingFormFields() {
        List<DocVerifyException.FieldError> missing = new ArrayList<>();
        if (applicantName == null || applicantName.isBlank()) {
            missing.add(new DocVerifyException.FieldError("applicantName", "is required"));
        }
        if (dateOfBirth == null) {
            missing.add(new DocVerifyException.FieldError("dateOfBirth", "is required"));
        }
        if (parentName == null || parentName.isBlank()) {
            missing.add(new DocVerifyException.FieldError("parentName", "is required"));
        }
        return missing;
    }

    public UUID getId() {
        return id;
    }

    public UUID getApplicantId() {
        return applicantId;
    }
        public UUID getChecklistId() {
        return checklistId;
    }

    public AdmissionCategory getCategory() {
        return category;
    }

    public int getAdmissionYear() {
        return admissionYear;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public String getApplicantName() {
        return applicantName;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public String getParentName() {
        return parentName;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }
}
