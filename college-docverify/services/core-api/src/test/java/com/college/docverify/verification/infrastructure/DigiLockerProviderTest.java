package com.college.docverify.verification.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.college.docverify.common.model.DocumentType;
import com.college.docverify.common.security.SecretCipher;
import com.college.docverify.verification.domain.DigiLockerGateway;
import com.college.docverify.verification.domain.DigiLockerGateway.IssuedDocument;
import com.college.docverify.verification.domain.DigiLockerLink;
import com.college.docverify.verification.domain.DigiLockerLinkRepository;
import com.college.docverify.verification.domain.ProviderRejectedException;
import com.college.docverify.verification.domain.ProviderUnavailableException;
import com.college.docverify.verification.domain.VerificationContext;
import com.college.docverify.verification.domain.VerificationResult;
import com.college.docverify.verification.domain.VerificationStatus;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class DigiLockerProviderTest {

    private static final Instant NOW = Instant.parse("2026-12-25T10:00:00Z");
    private static final SecretCipher CIPHER = new SecretCipher("test-key-0123456789-abcdef-0123456789");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final byte[] FILE = "%PDF-1.4 issued marksheet".getBytes(StandardCharsets.UTF_8);

    private static final class FakeGateway implements DigiLockerGateway {
        boolean configured = true;
        List<IssuedDocument> issued = List.of();
        Map<String, byte[]> files = new HashMap<>();
        RuntimeException listError;
        RuntimeException refreshError;
        LinkedToken refreshed;
        final AtomicInteger listCalls = new AtomicInteger();
        final AtomicInteger refreshCalls = new AtomicInteger();
        String lastToken;

        @Override
        public boolean configured() {
            return configured;
        }

        @Override
        public String authorizeUrl(String state, String codeChallenge) {
            return "https://api.digitallocker.gov.in/public/oauth2/1/authorize?state=" + state;
        }

        @Override
        public LinkedToken exchange(String code, String codeVerifier) {
            throw new UnsupportedOperationException();
        }

        @Override
        public LinkedToken refresh(String refreshToken) {
            refreshCalls.incrementAndGet();
            if (refreshError != null) {
                throw refreshError;
            }
            return refreshed;
        }

        @Override
        public List<IssuedDocument> listIssued(String accessToken) {
            lastToken = accessToken;
            listCalls.incrementAndGet();
            if (listError != null) {
                throw listError;
            }
            return issued;
        }

        @Override
        public byte[] fetchFile(String accessToken, String uri) {
            return files.get(uri);
        }
    }

    private static final class FakeLinks implements DigiLockerLinkRepository {
        DigiLockerLink link;
        int saves;

        @Override
        public DigiLockerLink save(DigiLockerLink saved) {
            saves++;
            return saved;
        }

        @Override
        public Optional<DigiLockerLink> findByState(String state) {
            return link != null && link.getState().equals(state) ? Optional.of(link) : Optional.empty();
        }

        @Override
        public Optional<DigiLockerLink> findLatestLinked(UUID userId) {
            return link != null && link.isLinked() && link.getUserId().equals(userId)
                    ? Optional.of(link) : Optional.empty();
        }
    }

    private static VerificationProperties properties() {
        return new VerificationProperties(
                new VerificationProperties.DigiLocker("https://api.example", "client-id", "client-secret",
                        "https://college.example/api/v1/digilocker/callback", 1000, 1000),
                new VerificationProperties.Qr("x"), new VerificationProperties.Retry(2, 0),
                new VerificationProperties.Circuit(5, 60));
    }

    private static DigiLockerLink linked(UUID userId) {
        DigiLockerLink link = DigiLockerLink.start(userId, "state-" + UUID.randomUUID(), "verifier", NOW.minusSeconds(60));
        link.markLinked(CIPHER.encrypt("access-token"), CIPHER.encrypt("refresh-token"),
                NOW.plusSeconds(3600), NOW.plusSeconds(86400), NOW.minusSeconds(30));
        return link;
    }

    private static VerificationContext context(UUID applicantId, DocumentType type, String sha256, boolean consent) {
        return new VerificationContext(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), applicantId,
                type, UUID.randomUUID(), "application/pdf", sha256, consent, Map.of());
    }

    private static String sha256Hex(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    @Test
    void unconfiguredOrNoLinkOrNoConsentGoesToManualOrUnavailable() {
        FakeGateway gateway = new FakeGateway();
        FakeLinks links = new FakeLinks();
        UUID applicant = UUID.randomUUID();

        gateway.configured = false;
        VerificationResult unconfigured = provider(gateway, links).verify(context(applicant,
                DocumentType.TWELFTH_MARKSHEET, "sha", true));
        assertThat(unconfigured.status()).isEqualTo(VerificationStatus.SOURCE_UNAVAILABLE);

        gateway.configured = true;
        VerificationResult noConsent = provider(gateway, links).verify(context(applicant,
                DocumentType.TWELFTH_MARKSHEET, "sha", false));
        assertThat(noConsent.status()).isEqualTo(VerificationStatus.MANUAL_REVIEW_REQUIRED);
        assertThat(noConsent.detail()).contains("consent");

        VerificationResult noLink = provider(gateway, links).verify(context(applicant,
                DocumentType.TWELFTH_MARKSHEET, "sha", true));
        assertThat(noLink.status()).isEqualTo(VerificationStatus.MANUAL_REVIEW_REQUIRED);
        assertThat(noLink.detail()).contains("linked");
        assertThat(gateway.listCalls.get()).isZero();
    }

    @Test
    void issuedCopyWithSameHashIsVerified() throws Exception {
        FakeGateway gateway = new FakeGateway();
        UUID applicant = UUID.randomUUID();
        FakeLinks links = new FakeLinks();
        links.link = linked(applicant);
        gateway.issued = List.of(
                new IssuedDocument("in.gov.cbse-10", "Class X Marksheet", "MARKSHEET", "CBSE", "application/pdf", "2022-05-01"),
                new IssuedDocument("in.gov.cbse-12", "Class XII Marksheet", "MARKSHEET", "CBSE", "application/pdf", "2024-05-01"));
        gateway.files.put("in.gov.cbse-12", FILE);

        VerificationResult result = provider(gateway, links).verify(context(applicant,
                DocumentType.TWELFTH_MARKSHEET, sha256Hex(FILE), true));

        assertThat(result.status()).isEqualTo(VerificationStatus.VERIFIED);
        assertThat(result.sourceRef()).isEqualTo("in.gov.cbse-12");
        assertThat(result.detail()).contains("CBSE");
        assertThat(result.attempts()).isEqualTo(1);
        assertThat(gateway.lastToken).isEqualTo("access-token");
    }

    @Test
    void issuedCopyWithAnotherFileIsManualAndMissingDocumentIsManual() throws Exception {
        FakeGateway gateway = new FakeGateway();
        UUID applicant = UUID.randomUUID();
        FakeLinks links = new FakeLinks();
        links.link = linked(applicant);
        gateway.issued = List.of(new IssuedDocument("in.gov.cbse-12", "Class XII Marksheet", "MARKSHEET",
                "CBSE", "application/pdf", "2024-05-01"));
        gateway.files.put("in.gov.cbse-12", FILE);

        VerificationResult differs = provider(gateway, links).verify(context(applicant,
                DocumentType.TWELFTH_MARKSHEET, "0000", true));
        assertThat(differs.status()).isEqualTo(VerificationStatus.MANUAL_REVIEW_REQUIRED);
        assertThat(differs.sourceRef()).isEqualTo("in.gov.cbse-12");
        assertThat(differs.detail()).contains("differs");

        VerificationResult noMatch = provider(gateway, links).verify(context(applicant,
                DocumentType.DEGREE_CERTIFICATE, sha256Hex(FILE), true));
        assertThat(noMatch.status()).isEqualTo(VerificationStatus.MANUAL_REVIEW_REQUIRED);
        assertThat(noMatch.detail()).contains("No matching");
    }

    @Test
    void expiredAccessTokenIsRefreshedAndSaved() throws Exception {
        FakeGateway gateway = new FakeGateway();
        UUID applicant = UUID.randomUUID();
        FakeLinks links = new FakeLinks();
        DigiLockerLink link = DigiLockerLink.start(applicant, "state-refresh", "verifier", NOW.minusSeconds(7200));
        link.markLinked(CIPHER.encrypt("old-access"), CIPHER.encrypt("old-refresh"),
                NOW.minusSeconds(60), NOW.plusSeconds(86400), NOW.minusSeconds(7000));
        links.link = link;
        gateway.refreshed = new DigiLockerGateway.LinkedToken("new-access", "new-refresh",
                NOW.plusSeconds(3600), NOW.plusSeconds(86400));
        gateway.issued = List.of(new IssuedDocument("in.gov.cbse-12", "Class XII Marksheet", "MARKSHEET",
                "CBSE", "application/pdf", "2024-05-01"));
        gateway.files.put("in.gov.cbse-12", FILE);

        VerificationResult result = provider(gateway, links).verify(context(applicant,
                DocumentType.TWELFTH_MARKSHEET, sha256Hex(FILE), true));

        assertThat(result.status()).isEqualTo(VerificationStatus.VERIFIED);
        assertThat(gateway.refreshCalls.get()).isEqualTo(1);
        assertThat(gateway.lastToken).isEqualTo("new-access");
        assertThat(links.saves).isEqualTo(1);
        assertThat(CIPHER.decrypt(link.getAccessToken())).isEqualTo("new-access");
        assertThat(CIPHER.decrypt(link.getRefreshToken())).isEqualTo("new-refresh");
    }

    @Test
    void rejectedRequestIsUnavailableWithoutRetryAndServerErrorsAreRetried() {
        FakeGateway gateway = new FakeGateway();
        UUID applicant = UUID.randomUUID();
        FakeLinks links = new FakeLinks();
        links.link = linked(applicant);

        gateway.listError = new ProviderRejectedException("HTTP 401");
        VerificationResult rejected = provider(gateway, links).verify(context(applicant,
                DocumentType.TWELFTH_MARKSHEET, "sha", true));
        assertThat(rejected.status()).isEqualTo(VerificationStatus.SOURCE_UNAVAILABLE);
        assertThat(rejected.attempts()).isEqualTo(1);
        assertThat(gateway.listCalls.get()).isEqualTo(1);

        gateway.listError = new ProviderUnavailableException("HTTP 503", 0);
        VerificationResult failed = provider(gateway, links).verify(context(applicant,
                DocumentType.TWELFTH_MARKSHEET, "sha", true));
        assertThat(failed.status()).isEqualTo(VerificationStatus.SOURCE_UNAVAILABLE);
        assertThat(gateway.listCalls.get()).isEqualTo(1 + 2);
    }

    private static DigiLockerProvider provider(FakeGateway gateway, FakeLinks links) {
        VerificationProperties properties = properties();
        ProviderCallGuard guard = new ProviderCallGuard(properties, new InMemoryCircuitStateStore(properties, CLOCK));
        return new DigiLockerProvider(gateway, links, guard, CIPHER, CLOCK);
    }
}
