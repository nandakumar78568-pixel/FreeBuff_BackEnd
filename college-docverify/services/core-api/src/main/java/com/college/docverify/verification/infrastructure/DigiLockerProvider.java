package com.college.docverify.verification.infrastructure;

import com.college.docverify.common.model.DocumentType;
import com.college.docverify.common.security.SecretCipher;
import com.college.docverify.verification.domain.DigiLockerGateway;
import com.college.docverify.verification.domain.DigiLockerGateway.IssuedDocument;
import com.college.docverify.verification.domain.DigiLockerGateway.LinkedToken;
import com.college.docverify.verification.domain.DigiLockerLink;
import com.college.docverify.verification.domain.DigiLockerLinkRepository;
import com.college.docverify.verification.domain.ProviderRejectedException;
import com.college.docverify.verification.domain.ProviderUnavailableException;
import com.college.docverify.verification.domain.VerificationContext;
import com.college.docverify.verification.domain.VerificationProvider;
import com.college.docverify.verification.domain.VerificationResult;
import com.college.docverify.verification.domain.VerificationStatus;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Real DigiLocker adapter (API Setu requester API v1.12). It uses the applicant's linked
 * DigiLocker access token to list the applicant's issued documents, finds the document that
 * matches the uploaded document type, downloads the issued copy and compares its sha256 with
 * the uploaded file. 5xx and network errors are retried and protected by the circuit breaker.
 */
@Component
@Order(10)
class DigiLockerProvider implements VerificationProvider {

    static final String NAME = "DIGILOCKER";

    private static final Set<DocumentType> SUPPORTED = EnumSet.of(
            DocumentType.TENTH_MARKSHEET, DocumentType.TWELFTH_MARKSHEET, DocumentType.DEGREE_CERTIFICATE,
            DocumentType.DIPLOMA_CERTIFICATE, DocumentType.TRANSFER_CERTIFICATE, DocumentType.ENTRANCE_SCORE_CARD);

    /** Words in the issued document name or doctype that identify each document type. Tune after testing real accounts. */
    private static final Map<DocumentType, List<String>> KEYWORDS = Map.of(
            DocumentType.TENTH_MARKSHEET, List.of("class 10", "class x", "10th", "tenth", "sslc"),
            DocumentType.TWELFTH_MARKSHEET, List.of("class 12", "class xii", "12th", "twelfth", "hsc",
                    "intermediate", "higher secondary"),
            DocumentType.DEGREE_CERTIFICATE, List.of("degree", "graduation", "bachelor"),
            DocumentType.DIPLOMA_CERTIFICATE, List.of("diploma"),
            DocumentType.TRANSFER_CERTIFICATE, List.of("transfer", "migration"),
            DocumentType.ENTRANCE_SCORE_CARD, List.of("entrance", "score card", "scorecard", "rank card"));

    private final DigiLockerGateway gateway;
    private final DigiLockerLinkRepository links;
    private final ProviderCallGuard guard;
    private final SecretCipher cipher;
    private final Clock clock;

    DigiLockerProvider(DigiLockerGateway gateway, DigiLockerLinkRepository links, ProviderCallGuard guard,
            SecretCipher cipher, Clock clock) {
        this.gateway = gateway;
        this.links = links;
        this.guard = guard;
        this.cipher = cipher;
        this.clock = clock;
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
        if (!gateway.configured()) {
            return VerificationResult.unavailable("DigiLocker is not configured on this server.", 0);
        }
        if (!context.digiLockerConsent()) {
            return VerificationResult.of(VerificationStatus.MANUAL_REVIEW_REQUIRED, null,
                    "Applicant has not given DigiLocker consent.");
        }
        Instant now = clock.instant();
        DigiLockerLink link = links.findLatestLinked(context.applicantId()).orElse(null);
        if (link == null) {
            return VerificationResult.of(VerificationStatus.MANUAL_REVIEW_REQUIRED, null,
                    "Applicant has not linked a DigiLocker account.");
        }
        try {
            ProviderCallGuard.Attempted<VerificationResult> attempted =
                    guard.call(NAME, () -> fetch(context, link, now));
            VerificationResult result = attempted.value();
            return new VerificationResult(result.status(), result.sourceRef(), result.detail(),
                    attempted.attempts());
        } catch (ProviderUnavailableException e) {
            return VerificationResult.unavailable("DigiLocker unavailable: " + e.getMessage(), e.attempts());
        }
    }

    private VerificationResult fetch(VerificationContext context, DigiLockerLink link, Instant now) {
        if (link.getConsentValidTill() != null && !link.getConsentValidTill().isAfter(now)) {
            return manual(null, "DigiLocker consent has expired; the applicant must link again.");
        }
        String accessToken = decryptOrNull(link.getAccessToken());
        boolean accessExpired = link.getExpiresAt() != null && !link.getExpiresAt().isAfter(now);
        if (accessToken == null || accessExpired) {
            String refreshToken = decryptOrNull(link.getRefreshToken());
            if (refreshToken == null) {
                return manual(null, "DigiLocker link has expired; the applicant must link again.");
            }
            LinkedToken refreshed;
            try {
                refreshed = gateway.refresh(refreshToken);
            } catch (ProviderRejectedException e) {
                return VerificationResult.unavailable(
                        "DigiLocker rejected the token refresh; the applicant must link again.", 1);
            }
            accessToken = refreshed.accessToken();
            link.updateToken(cipher.encrypt(refreshed.accessToken()),
                    refreshed.refreshToken() == null ? null : cipher.encrypt(refreshed.refreshToken()),
                    refreshed.expiresAt(), refreshed.consentValidTill());
            links.save(link);
        }

        List<IssuedDocument> issued;
        try {
            issued = gateway.listIssued(accessToken);
        } catch (ProviderRejectedException e) {
            return VerificationResult.unavailable("DigiLocker rejected the document list request.", 1);
        }
        Optional<IssuedDocument> match = match(context.documentType(), issued);
        if (match.isEmpty()) {
            return manual(null, "No matching issued document was found in the applicant's DigiLocker account.");
        }
        IssuedDocument document = match.get();
        byte[] file;
        try {
            file = gateway.fetchFile(accessToken, document.uri());
        } catch (ProviderRejectedException e) {
            return VerificationResult.unavailable("DigiLocker rejected the file request.", 1);
        }
        if (file == null || file.length == 0) {
            return manual(document.uri(), "DigiLocker returned an empty file for the issued document.");
        }
        if (context.sha256() != null && !context.sha256().isBlank()
                && sha256Hex(file).equalsIgnoreCase(context.sha256())) {
            String issuer = document.issuer() == null || document.issuer().isBlank()
                    ? "" : " (issuer: " + document.issuer() + ")";
            return VerificationResult.of(VerificationStatus.VERIFIED, document.uri(),
                    "Issued copy matches the uploaded file" + issuer + ".");
        }
        return manual(document.uri(),
                "Issued document found, but the file differs from the uploaded copy; check by hand.");
    }

    private static VerificationResult manual(String sourceRef, String detail) {
        return VerificationResult.of(VerificationStatus.MANUAL_REVIEW_REQUIRED, sourceRef, detail);
    }

    /** First issued document whose name or doctype has a keyword of the uploaded document type. */
    static Optional<IssuedDocument> match(DocumentType type, List<IssuedDocument> issued) {
        List<String> keywords = KEYWORDS.get(type);
        if (keywords == null) {
            return Optional.empty();
        }
        for (IssuedDocument document : issued) {
            String text = ((document.name() == null ? "" : document.name()) + " "
                    + (document.doctype() == null ? "" : document.doctype())).toLowerCase(Locale.ROOT);
            for (String keyword : keywords) {
                if (text.contains(keyword)) {
                    return Optional.of(document);
                }
            }
        }
        return Optional.empty();
    }

    private String decryptOrNull(String encrypted) {
        if (encrypted == null || encrypted.isBlank()) {
            return null;
        }
        try {
            return cipher.decrypt(encrypted);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String sha256Hex(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

}
