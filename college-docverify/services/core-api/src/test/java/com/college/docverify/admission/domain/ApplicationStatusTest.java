package com.college.docverify.admission.domain;

import static com.college.docverify.admission.domain.ApplicationStatus.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.error.ErrorKind;
import org.junit.jupiter.api.Test;

class ApplicationStatusTest {

    @Test
    void happyPathIsAllowedStepByStep() {
        assertThat(DRAFT.canTransitionTo(SUBMITTED)).isTrue();
        assertThat(SUBMITTED.canTransitionTo(PROCESSING)).isTrue();
        assertThat(PROCESSING.canTransitionTo(UNDER_REVIEW)).isTrue();
        assertThat(UNDER_REVIEW.canTransitionTo(APPROVED)).isTrue();
        assertThat(UNDER_REVIEW.canTransitionTo(REJECTED)).isTrue();
    }

    @Test
    void correctionLoopGoesBackToSubmitted() {
        assertThat(PROCESSING.canTransitionTo(CORRECTION_REQUESTED)).isTrue();
        assertThat(UNDER_REVIEW.canTransitionTo(CORRECTION_REQUESTED)).isTrue();
        assertThat(CORRECTION_REQUESTED.canTransitionTo(SUBMITTED)).isTrue();
    }

    @Test
    void onlyDraftAndCorrectionRequestedCanBeWithdrawn() {
        assertThat(DRAFT.canTransitionTo(WITHDRAWN)).isTrue();
        assertThat(CORRECTION_REQUESTED.canTransitionTo(WITHDRAWN)).isTrue();
        assertThat(SUBMITTED.canTransitionTo(WITHDRAWN)).isFalse();
        assertThat(UNDER_REVIEW.canTransitionTo(WITHDRAWN)).isFalse();
    }

    @Test
    void shortcutsAreIllegal() {
        assertThat(DRAFT.canTransitionTo(APPROVED)).isFalse();
        assertThat(SUBMITTED.canTransitionTo(UNDER_REVIEW)).isFalse();
        assertThat(PROCESSING.canTransitionTo(APPROVED)).isFalse();
        assertThat(PROCESSING.canTransitionTo(REJECTED)).isFalse();   // a rejection is a human decision after review
    }

    @Test
    void finalStatesHaveNoWayOut() {
        for (ApplicationStatus finalState : new ApplicationStatus[] {APPROVED, REJECTED, WITHDRAWN}) {
            assertThat(finalState.allowedNext()).isEmpty();
        }
    }

    @Test
    void illegalTransitionThrowsConflict() {
        assertThatThrownBy(() -> APPROVED.transitionTo(DRAFT))
                .isInstanceOfSatisfying(DocVerifyException.class, e -> {
                    assertThat(e.kind()).isEqualTo(ErrorKind.CONFLICT);
                    assertThat(e.code()).isEqualTo("illegal-status-transition");
                });
    }

    @Test
    void onlyDraftAndCorrectionRequestedAreEditable() {
        for (ApplicationStatus status : ApplicationStatus.values()) {
            assertThat(status.isEditable()).isEqualTo(status == DRAFT || status == CORRECTION_REQUESTED);
        }
    }
}
