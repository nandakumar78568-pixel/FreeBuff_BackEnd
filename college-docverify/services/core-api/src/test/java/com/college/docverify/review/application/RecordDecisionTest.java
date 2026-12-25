package com.college.docverify.review.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.college.docverify.admission.application.ApplicationLookup;
import com.college.docverify.admission.application.ApplicationWorkflow;
import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import com.college.docverify.review.domain.Decision;
import com.college.docverify.review.domain.DecisionOutcome;
import com.college.docverify.review.domain.DecisionRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class RecordDecisionTest {

    private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");
    private static final UUID APP_ID = UUID.randomUUID();

    private final DecisionRepository decisions = mock(DecisionRepository.class);
    private final ApplicationLookup applications = mock(ApplicationLookup.class);
    private final ApplicationWorkflow workflow = mock(ApplicationWorkflow.class);
    private final AuditRecorder audit = mock(AuditRecorder.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final RecordDecision record = new RecordDecision(decisions, applications, workflow, audit, events,
            Clock.fixed(NOW, ZoneOffset.UTC));

    private void stubSave() {
        when(decisions.save(any(Decision.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void verifierCanRequestCorrectionButCannotApproveOrReject() {
        CurrentUser verifier = new CurrentUser(UUID.randomUUID(), Role.VERIFIER);
        assertThatThrownBy(() -> record.execute(verifier, APP_ID, DecisionOutcome.APPROVE, "ok", null))
                .isInstanceOfSatisfying(DocVerifyException.class, e -> assertThat(e.kind().httpStatus()).isEqualTo(403));
        assertThatThrownBy(() -> record.execute(verifier, APP_ID, DecisionOutcome.REJECT, "no", null))
                .isInstanceOfSatisfying(DocVerifyException.class, e -> assertThat(e.kind().httpStatus()).isEqualTo(403));

        stubSave();
        Instant deadline = NOW.plusSeconds(86400);
        DecisionView view = record.execute(verifier, APP_ID, DecisionOutcome.REQUEST_CORRECTION, " fix name ", deadline);
        assertThat(view.outcome()).isEqualTo(DecisionOutcome.REQUEST_CORRECTION);
        assertThat(view.reason()).isEqualTo("fix name");
        verify(workflow).applyDecision(verifier, APP_ID, "REQUEST_CORRECTION", deadline);
        verify(events).publishEvent(any(DecisionRecordedEvent.class));
    }

    @Test
    void applicantAndOtherRolesCannotDecide() {
        CurrentUser applicant = new CurrentUser(UUID.randomUUID(), Role.APPLICANT);
        assertThatThrownBy(() -> record.execute(applicant, APP_ID, DecisionOutcome.APPROVE, "ok", null))
                .isInstanceOfSatisfying(DocVerifyException.class, e -> assertThat(e.kind().httpStatus()).isEqualTo(403));
        CurrentUser admin = new CurrentUser(UUID.randomUUID(), Role.ADMIN);
        assertThatThrownBy(() -> record.execute(admin, APP_ID, DecisionOutcome.APPROVE, "ok", null))
                .isInstanceOfSatisfying(DocVerifyException.class, e -> assertThat(e.kind().httpStatus()).isEqualTo(403));
    }

    @Test
    void reasonIsAlwaysRequired() {
        CurrentUser officer = new CurrentUser(UUID.randomUUID(), Role.ADMISSION_OFFICER);
        assertThatThrownBy(() -> record.execute(officer, APP_ID, DecisionOutcome.APPROVE, "  ", null))
                .isInstanceOfSatisfying(DocVerifyException.class, e -> assertThat(e.code()).isEqualTo("reason-required"));
    }

    @Test
    void correctionRequestNeedsAFutureDeadline() {
        CurrentUser officer = new CurrentUser(UUID.randomUUID(), Role.ADMISSION_OFFICER);
        assertThatThrownBy(() -> record.execute(officer, APP_ID, DecisionOutcome.REQUEST_CORRECTION, "fix", null))
                .isInstanceOfSatisfying(DocVerifyException.class, e -> assertThat(e.code()).isEqualTo("deadline-required"));
        assertThatThrownBy(() -> record.execute(officer, APP_ID, DecisionOutcome.REQUEST_CORRECTION, "fix", NOW))
                .isInstanceOfSatisfying(DocVerifyException.class, e -> assertThat(e.code()).isEqualTo("deadline-required"));
    }

    @Test
    void admissionOfficerApprovesWithReason() {
        CurrentUser officer = new CurrentUser(UUID.randomUUID(), Role.ADMISSION_OFFICER);
        stubSave();
        DecisionView view = record.execute(officer, APP_ID, DecisionOutcome.APPROVE, "All checks passed", null);
        assertThat(view.outcome()).isEqualTo(DecisionOutcome.APPROVE);
        assertThat(view.reviewerId()).isEqualTo(officer.id());
        verify(workflow).applyDecision(eq(officer), eq(APP_ID), eq("APPROVE"), eq(null));
        verify(audit).record(eq(officer), eq("DECISION_RECORDED"), eq("APPLICATION"), eq(APP_ID), any(String.class));
    }
}
