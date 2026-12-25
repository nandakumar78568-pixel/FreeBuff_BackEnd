package com.college.docverify.verification.infrastructure;

import com.college.docverify.common.model.DocumentType;
import com.college.docverify.verification.domain.VerificationContext;
import com.college.docverify.verification.domain.VerificationProvider;
import com.college.docverify.verification.domain.VerificationResult;
import com.college.docverify.verification.domain.VerificationStatus;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * QR code adapter for state-issued certificates. The AI service reads a line like
 * "QR: DVQR.<payload>.<signature>" into the extracted field qrCode. The signature is an
 * HMAC-SHA256 with the college QR secret over "DVQR.<payload>", and the payload names the
 * document type, holder name and date of birth. A bad signature or a different holder is a
 * MISMATCH_DETECTED; no QR code sends the case to the manual queue.
 */
@Component
@Order(20)
class QrProvider implements VerificationProvider {

    static final String NAME = "QR";
    private static final Set<DocumentType> SUPPORTED = EnumSet.of(DocumentType.COMMUNITY_CERTIFICATE,
            DocumentType.INCOME_CERTIFICATE, DocumentType.ID_PROOF);
    private static final JsonMapper MAPPER = JsonMapper.builder().build();
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final VerificationProperties properties;

    QrProvider(VerificationProperties properties) {
        this.properties = properties;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public boolean supports(DocumentType type) {
        return SUPPORTED.contains(type);
    }

    @Override
    public VerificationResult verify(VerificationContext context) {
        String qr = context.extractedFields().get("qrCode");
        if (qr == null || qr.isBlank()) {
            return VerificationResult.of(VerificationStatus.MANUAL_REVIEW_REQUIRED, null,
                    "No QR code was found on the document.");
        }
        String secret = properties.qr().secret();
        if (secret.isBlank()) {
            return VerificationResult.unavailable("QR verification is not configured on this server.", 0);
        }
        String[] parts = qr.trim().split("\\.");
        if (parts.length != 3 || !parts[0].equals("DVQR")) {
            return mismatch("QR code format is not recognised.");
        }
        String signed = parts[0] + "." + parts[1];
        String expected = sign(secret, signed);
        if (expected == null || !MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                parts[2].getBytes(StandardCharsets.UTF_8))) {
            return mismatch("QR signature is not valid.");
        }
        Map<String, Object> data;
        try {
            data = MAPPER.readValue(Base64.getUrlDecoder().decode(parts[1]), MAP_TYPE);
        } catch (RuntimeException e) {
            return mismatch("QR payload cannot be read.");
        }
        String docType = data.get("docType") == null ? "" : String.valueOf(data.get("docType"));
        if (!docType.equals(context.documentType().name())) {
            return mismatch("QR belongs to " + docType + " but the document is " + context.documentType() + ".");
        }
        String qrName = data.get("name") == null ? null : String.valueOf(data.get("name"));
        String docName = context.extractedFields().get("studentName");
        if (qrName != null && docName != null && !docName.isBlank()
                && !normalize(qrName).equals(normalize(docName))) {
            return mismatch("Name on the QR code does not match the document.");
        }
        String qrDob = data.get("dob") == null ? null : String.valueOf(data.get("dob"));
        String docDob = context.extractedFields().get("dateOfBirth");
        if (qrDob != null && docDob != null && !docDob.isBlank() && !qrDob.trim().equals(docDob.trim())) {
            return mismatch("Date of birth on the QR code does not match the document.");
        }
        return VerificationResult.of(VerificationStatus.VERIFIED, "qr:" + parts[2].substring(0,
                Math.min(12, parts[2].length())), "QR signature and holder details match.");
    }

    private static VerificationResult mismatch(String detail) {
        return VerificationResult.of(VerificationStatus.MISMATCH_DETECTED, null, detail);
    }

    private static String normalize(String value) {
        return value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    static String sign(String secret, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return null;
        }
    }
}
