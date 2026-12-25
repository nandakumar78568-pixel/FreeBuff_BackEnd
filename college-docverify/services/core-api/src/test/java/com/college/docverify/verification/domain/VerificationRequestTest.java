package com.college.docverify.verification.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.college.docverify.common.error.DocVerifyException;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class VerificationRequestTest {

    private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");

    @Test
    void startsPendingAndStoresTheProviderAnswer() {
        VerificationRequest request = VerificationRequest.start(UUID.randomUUID(), UUID.randomUUID(),
                "DIGILOCKER", UUID.randomUUID(), NOW);
        assertThat(request.getStatus()).isEqualTo(VerificationStatus.PENDING);

        request.complete(new VerificationResult(VerificationStatus.VERIFIED, "dl://abc", "ok", 2),
                NOW.plusSeconds(5));
        assertThat(request.getStatus()).isEqualTo(VerificationStatus.VERIFIED);
        assertThat(request.getSourceRef()).isEqualTo("dl://abc");
        assertThat(request.getAttempts()).isEqualTo(2);
        assertThat(request.getRespondedAt()).isEqualTo(NOW.plusSeconds(5));

        // A finished request is not changed again.
        request.complete(new VerificationResult(VerificationStatus.EXPIRED, null, "late", 1), NOW.plusSeconds(9));
        assertThat(request.getStatus()).isEqualTo(VerificationStatus.VERIFIED);
        assertThat(request.getAttempts()).isEqualTo(2);
    }

    @Test
    void onlyAManualReviewRequestCanBeResolvedByHand() {
        VerificationRequest request = VerificationRequest.start(UUID.randomUUID(), UUID.randomUUID(),
                "MANUAL", UUID.randomUUID(), NOW);
        UUID verifier = UUID.randomUUID();
        assertThatThrownBy(() -> request.resolveManually(verifier, VerificationStatus.VERIFIED, "looks fine", NOW))
                .isInstanceOfSatisfying(DocVerifyException.class,
                        e -> assertThat(e.code()).isEqualTo("not-manual-review"));

        request.complete(VerificationResult.of(VerificationStatus.MANUAL_REVIEW_REQUIRED, null, "needs a person"),
                NOW.plusSeconds(1));
        request.resolveManually(verifier, VerificationStatus.VERIFIED, "photo is clear", NOW.plusSeconds(2));
        assertThat(request.getStatus()).isEqualTo(VerificationStatus.VERIFIED);
        assertThat(request.getResolvedBy()).isEqualTo(verifier);
        assertThat(request.getResolvedAt()).isEqualTo(NOW.plusSeconds(2));
        assertThat(request.getDetail()).contains("manual check: photo is clear");
    }

    @Test
    void manualResolutionAcceptsOnlyFinalStatuses() {
        VerificationRequest request = VerificationRequest.start(UUID.randomUUID(), UUID.randomUUID(),
                "MANUAL", UUID.randomUUID(), NOW);
        request.complete(VerificationResult.of(VerificationStatus.MANUAL_REVIEW_REQUIRED, null, "needs a person"), NOW);
        assertThatThrownBy(() -> request.resolveManually(UUID.randomUUID(), VerificationStatus.SOURCE_UNAVAILABLE,
                "x", NOW))
                .isInstanceOfSatisfying(DocVerifyException.class,
                        e -> assertThat(e.code()).isEqualTo("invalid-manual-outcome"));
        VerificationRequest fresh = VerificationRequest.start(UUID.randomUUID(), UUID.randomUUID(),
                "MANUAL", UUID.randomUUID(), NOW);
        assertThatThrownBy(() -> fresh.complete(VerificationResult.of(VerificationStatus.PENDING, null, "x"), NOW))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
