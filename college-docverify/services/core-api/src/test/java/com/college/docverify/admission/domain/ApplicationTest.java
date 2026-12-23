package com.college.docverify.admission.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.error.ErrorKind;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ApplicationTest {

    private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");

    private Application draft() {
        return Application.start(UUID.randomUUID(), AdmissionCategory.of("UG", "Undergraduate admission"), 2026, NOW);
    }

    private Application completeDraft() {
        Application application = draft();
        application.updateForm("Asha K", LocalDate.of(2007, 3, 14), "Kumar K", NOW);
        return application;
    }

    @Test
    void newApplicationStartsAsDraft() {
        assertThat(draft().getStatus()).isEqualTo(ApplicationStatus.DRAFT);
    }

    @Test
    void patchOnlyChangesTheFieldsThatAreSent() {
        Application application = completeDraft();
        application.updateForm(null, null, "Ravi K", NOW);
        assertThat(application.getApplicantName()).isEqualTo("Asha K");
        assertThat(application.getParentName()).isEqualTo("Ravi K");
    }

    @Test
    void incompleteFormCannotBeSubmittedAndListsTheMissingFields() {
        Application application = draft();
        application.updateForm("Asha K", null, null, NOW);

        assertThatThrownBy(() -> application.submit(NOW))
                .isInstanceOfSatisfying(DocVerifyException.class, e -> {
                    assertThat(e.kind()).isEqualTo(ErrorKind.BUSINESS_RULE);
                    assertThat(e.errors()).extracting(DocVerifyException.FieldError::field)
                            .containsExactlyInAnyOrder("dateOfBirth", "parentName");
                });
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.DRAFT);
    }

    @Test
    void completeFormIsSubmitted() {
        Application application = completeDraft();
        application.submit(NOW);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
        assertThat(application.getSubmittedAt()).isEqualTo(NOW);
    }

    @Test
    void submittedApplicationCannotBeEditedOrSubmittedAgain() {
        Application application = completeDraft();
        application.submit(NOW);

        assertThatThrownBy(() -> application.updateForm("Other", null, null, NOW))
                .isInstanceOfSatisfying(DocVerifyException.class,
                        e -> assertThat(e.code()).isEqualTo("application-not-editable"));
        assertThatThrownBy(() -> application.submit(NOW))
                .isInstanceOfSatisfying(DocVerifyException.class,
                        e -> assertThat(e.kind()).isEqualTo(ErrorKind.CONFLICT));
    }

    @Test
    void ownershipCheckUsesTheApplicantId() {
        UUID owner = UUID.randomUUID();
        Application application = Application.start(owner, AdmissionCategory.of("PG", "Postgraduate admission"), 2026, NOW);
        assertThat(application.isOwnedBy(owner)).isTrue();
        assertThat(application.isOwnedBy(UUID.randomUUID())).isFalse();
    }
}
