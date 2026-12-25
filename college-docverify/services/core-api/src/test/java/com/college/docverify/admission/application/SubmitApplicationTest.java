package com.college.docverify.admission.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.college.docverify.admission.domain.AdmissionCategory;
import com.college.docverify.admission.domain.Application;
import com.college.docverify.admission.domain.ApplicationRepository;
import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.checklist.application.ChecklistQueries;
import com.college.docverify.checklist.application.ChecklistRequirements;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.model.DocumentType;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import com.college.docverify.documents.application.DocumentQueries;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class SubmitApplicationTest {

    private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");

    private final ApplicationRepository applications = mock(ApplicationRepository.class);
    private final ChecklistQueries checklists = mock(ChecklistQueries.class);
    private final DocumentQueries documents = mock(DocumentQueries.class);
    private final AuditRecorder audit = mock(AuditRecorder.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final SubmitApplication submit = new SubmitApplication(applications, checklists, documents, audit,
            events, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void missingRequiredDocumentsAreListedAndNothingIsSaved() {
        CurrentUser me = new CurrentUser(UUID.randomUUID(), Role.APPLICANT);
        Application application = Application.start(me.id(), AdmissionCategory.of("UG", "Undergraduate admission"), 2026, NOW);
        application.updateForm("Asha K", LocalDate.of(2007, 3, 14), "Kumar K", NOW);
        UUID id = UUID.randomUUID();

        when(applications.findById(id)).thenReturn(Optional.of(application));
        when(checklists.requirementsFor(any())).thenReturn(new ChecklistRequirements(UUID.randomUUID(), 1,
                EnumSet.of(DocumentType.TWELFTH_MARKSHEET, DocumentType.PHOTO)));
        when(documents.presentTypes(any())).thenReturn(EnumSet.of(DocumentType.PHOTO));

        assertThatThrownBy(() -> submit.execute(me, id))
                .isInstanceOfSatisfying(DocVerifyException.class, e -> {
                    assertThat(e.code()).isEqualTo("documents-missing");
                    assertThat(e.errors()).extracting(DocVerifyException.FieldError::field)
                            .containsExactly("TWELFTH_MARKSHEET");
                });
        verify(applications, never()).save(any());
    }
}