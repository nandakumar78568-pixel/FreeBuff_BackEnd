package com.college.docverify.admission.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.college.docverify.common.error.DocVerifyException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ApplicationDecisionTest {

    private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");
    private static final Instant DEADLINE = Instant.parse("2027-01-05T10:00:00Z");

    private static Application submitted() {
        Application app = Application.start(UUID.randomUUID(), AdmissionCategory.of("UG", "Undergraduate"), 2026, NOW);
        app.updateForm("Asha K", LocalDate.of(2007, 3, 14), "Kumar K", NOW);
        app.submit(NOW);
        return app;
    }

    @Test
    void approveMovesThroughProcessingAndReviewThenApproves() {
        Application app = submitted();
        app.decide(ApplicationStatus.APPROVED, null, NOW);
        assertThat(app.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
    }

    @Test
    void correctionNeedsAFutureDeadline() {
        Application app = submitted();
        app.startProcessing(NOW);
        app.startReview(NOW);
        assertThatThrownBy(() -> app.decide(ApplicationStatus.CORRECTION_REQUESTED, null, NOW))
                .isInstanceOfSatisfying(DocVerifyException.class,
                        e -> assertThat(e.code()).isEqualTo("deadline-required"));
        assertThatThrownBy(() -> app.decide(ApplicationStatus.CORRECTION_REQUESTED, NOW, NOW))
                .isInstanceOf(DocVerifyException.class);
        assertThat(app.getStatus()).isEqualTo(ApplicationStatus.UNDER_REVIEW);
    }

    @Test
    void correctionSetsDeadlineAndResubmissionClearsIt() {
        Application app = submitted();
        app.startProcessing(NOW);
        app.startReview(NOW);
        app.decide(ApplicationStatus.CORRECTION_REQUESTED, DEADLINE, NOW);
        assertThat(app.getStatus()).isEqualTo(ApplicationStatus.CORRECTION_REQUESTED);
        assertThat(app.getCorrectionDeadline()).isEqualTo(DEADLINE);

        app.submit(NOW.plusSeconds(60));
        assertThat(app.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
        assertThat(app.getCorrectionDeadline()).isNull();
    }

    @Test
    void decidedApplicationCannotBeDecidedAgainOrAssigned() {
        Application app = submitted();
        app.decide(ApplicationStatus.REJECTED, null, NOW);
        assertThatThrownBy(() -> app.decide(ApplicationStatus.APPROVED, null, NOW))
                .isInstanceOfSatisfying(DocVerifyException.class,
                        e -> assertThat(e.code()).isEqualTo("illegal-status-transition"));
        assertThatThrownBy(() -> app.assignReviewer(UUID.randomUUID(), NOW))
                .isInstanceOfSatisfying(DocVerifyException.class,
                        e -> assertThat(e.code()).isEqualTo("application-not-in-review"));
    }

    @Test
    void assignmentWorksOnlyWhileWaitingForReview() {
        Application app = submitted();
        UUID reviewer = UUID.randomUUID();
        app.assignReviewer(reviewer, NOW);
        assertThat(app.getAssignedReviewerId()).isEqualTo(reviewer);
        assertThat(app.getAssignedAt()).isEqualTo(NOW);
    }
}
