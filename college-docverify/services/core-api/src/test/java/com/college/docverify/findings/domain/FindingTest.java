package com.college.docverify.findings.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.error.ErrorKind;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FindingTest {

    @Test
    void aFindingIsAdvisoryAndOpenUntilReviewed() {
        Finding finding = Finding.open(UUID.randomUUID(), UUID.randomUUID(), null, "DATA_MISMATCH", "HIGH",
                "Name differs", "[]", Instant.now());
        assertThat(finding.isAdvisory()).isTrue();
        assertThat(finding.getStatus()).isEqualTo(FindingStatus.OPEN);
    }

    @Test
    void reviewerConfirmsOnceAndCannotReviewTwice() {
        Finding finding = Finding.open(UUID.randomUUID(), null, null, "MISSING_FIELD", "MEDIUM", "Name missing",
                null, Instant.now());
        UUID reviewer = UUID.randomUUID();
        finding.dispose(FindingStatus.CONFIRMED, reviewer, "Checked the marksheet", Instant.now());
        assertThat(finding.getStatus()).isEqualTo(FindingStatus.CONFIRMED);
        assertThat(finding.getReviewedBy()).isEqualTo(reviewer);

        assertThatThrownBy(() -> finding.dispose(FindingStatus.DISMISSED, reviewer, "again", Instant.now()))
                .isInstanceOfSatisfying(DocVerifyException.class,
                        e -> assertThat(e.kind()).isEqualTo(ErrorKind.CONFLICT));
    }

    @Test
    void openIsNotAValidDisposition() {
        Finding finding = Finding.open(UUID.randomUUID(), null, null, "OTHER", "LOW", "x", null, Instant.now());
        assertThatThrownBy(() -> finding.dispose(FindingStatus.OPEN, UUID.randomUUID(), "x", Instant.now()))
                .isInstanceOfSatisfying(DocVerifyException.class,
                        e -> assertThat(e.kind()).isEqualTo(ErrorKind.BAD_REQUEST));
    }
}
