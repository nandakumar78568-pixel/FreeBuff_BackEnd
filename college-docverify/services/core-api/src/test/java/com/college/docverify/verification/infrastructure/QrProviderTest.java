package com.college.docverify.verification.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.college.docverify.common.model.DocumentType;
import com.college.docverify.verification.domain.VerificationContext;
import com.college.docverify.verification.domain.VerificationResult;
import com.college.docverify.verification.domain.VerificationStatus;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class QrProviderTest {

    private static final String SECRET = "test-qr-secret-0123456789abcdef";

    private static VerificationProperties properties(String secret) {
        return new VerificationProperties(new VerificationProperties.DigiLocker("", "", "", "", 0, 0),
                new VerificationProperties.Qr(secret), new VerificationProperties.Retry(1, 0),
                new VerificationProperties.Circuit(1, 1));
    }

    private static String qr(String json, String secret) {
        String payload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(json.getBytes(StandardCharsets.UTF_8));
        String signature = QrProvider.sign(secret, "DVQR." + payload);
        return "DVQR." + payload + "." + signature;
    }

    private static VerificationContext context(DocumentType type, Map<String, String> fields) {
        return new VerificationContext(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                type, UUID.randomUUID(), "application/pdf", "sha", true, fields);
    }

    @Test
    void validSignedQrWithMatchingHolderIsVerified() {
        QrProvider provider = new QrProvider(properties(SECRET));
        String code = qr("{\"docType\":\"COMMUNITY_CERTIFICATE\",\"name\":\"Asha K\",\"dob\":\"2007-03-14\"}", SECRET);
        VerificationResult result = provider.verify(context(DocumentType.COMMUNITY_CERTIFICATE,
                Map.of("qrCode", code, "studentName", "Asha K", "dateOfBirth", "2007-03-14")));
        assertThat(result.status()).isEqualTo(VerificationStatus.VERIFIED);
        assertThat(result.sourceRef()).startsWith("qr:");
    }

    @Test
    void badSignatureIsAMismatch() {
        QrProvider provider = new QrProvider(properties(SECRET));
        String code = qr("{\"docType\":\"COMMUNITY_CERTIFICATE\",\"name\":\"Asha K\"}", "another-secret");
        VerificationResult result = provider.verify(context(DocumentType.COMMUNITY_CERTIFICATE,
                Map.of("qrCode", code, "studentName", "Asha K")));
        assertThat(result.status()).isEqualTo(VerificationStatus.MISMATCH_DETECTED);
        assertThat(result.detail()).contains("signature");
    }

    @Test
    void differentHolderOrDocumentTypeIsAMismatch() {
        QrProvider provider = new QrProvider(properties(SECRET));
        String code = qr("{\"docType\":\"COMMUNITY_CERTIFICATE\",\"name\":\"Asha Kumari\",\"dob\":\"2007-03-14\"}",
                SECRET);
        VerificationResult nameMismatch = provider.verify(context(DocumentType.COMMUNITY_CERTIFICATE,
                Map.of("qrCode", code, "studentName", "Asha K", "dateOfBirth", "2007-03-14")));
        assertThat(nameMismatch.status()).isEqualTo(VerificationStatus.MISMATCH_DETECTED);
        assertThat(nameMismatch.detail()).contains("Name");

        String incomeCode = qr("{\"docType\":\"INCOME_CERTIFICATE\",\"name\":\"Asha K\"}", SECRET);
        VerificationResult typeMismatch = provider.verify(context(DocumentType.COMMUNITY_CERTIFICATE,
                Map.of("qrCode", incomeCode, "studentName", "Asha K")));
        assertThat(typeMismatch.status()).isEqualTo(VerificationStatus.MISMATCH_DETECTED);
        assertThat(typeMismatch.detail()).contains("INCOME_CERTIFICATE");
    }

    @Test
    void noQrGoesToTheManualQueueAndMissingSecretIsUnavailable() {
        QrProvider provider = new QrProvider(properties(SECRET));
        VerificationResult noQr = provider.verify(context(DocumentType.ID_PROOF, Map.of("studentName", "Asha K")));
        assertThat(noQr.status()).isEqualTo(VerificationStatus.MANUAL_REVIEW_REQUIRED);

        String code = qr("{\"docType\":\"ID_PROOF\"}", SECRET);
        QrProvider unconfigured = new QrProvider(properties(""));
        VerificationResult unavailable = unconfigured.verify(context(DocumentType.ID_PROOF,
                Map.of("qrCode", code)));
        assertThat(unavailable.status()).isEqualTo(VerificationStatus.SOURCE_UNAVAILABLE);
    }
}
