package com.college.docverify.verification.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.security.SecretCipher;
import com.college.docverify.consent.application.GrantConsent;
import com.college.docverify.verification.domain.DigiLockerGateway;
import com.college.docverify.verification.domain.DigiLockerLink;
import com.college.docverify.verification.domain.DigiLockerLinkRepository;
import com.college.docverify.verification.domain.ProviderRejectedException;
import com.college.docverify.verification.domain.ProviderUnavailableException;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;

/**
 * GET /api/v1/digilocker/callback. DigiLocker sends the applicant's browser here with a one-time
 * code and state. The state ties the call to the pending link row; the code is exchanged for
 * tokens on the server, tokens are stored encrypted, and the DIGILOCKER_FETCH consent is recorded.
 * Messages in Outcome are fixed text only (no request values), so the HTML page is safe.
 */
@Service
public class CompleteDigiLockerLink {

    public record Outcome(boolean ok, String message) {
    }

    private final DigiLockerGateway gateway;
    private final DigiLockerLinkRepository links;
    private final SecretCipher cipher;
    private final GrantConsent grantConsent;
    private final AuditRecorder audit;
    private final Clock clock;

    public CompleteDigiLockerLink(DigiLockerGateway gateway, DigiLockerLinkRepository links, SecretCipher cipher,
            GrantConsent grantConsent, AuditRecorder audit, Clock clock) {
        this.gateway = gateway;
        this.links = links;
        this.cipher = cipher;
        this.grantConsent = grantConsent;
        this.audit = audit;
        this.clock = clock;
    }

    public Outcome execute(String state, String code, String error) {
        Instant now = clock.instant();
        if (state == null || state.isBlank()) {
            return new Outcome(false, "The DigiLocker callback has no state value.");
        }
        DigiLockerLink link = links.findByState(state).orElse(null);
        if (link == null || !link.isPending(now)) {
            return new Outcome(false, "This DigiLocker link request is not valid or has expired. Start again from the application.");
        }
        if (error != null && !error.isBlank()) {
            link.markFailed();
            links.save(link);
            return new Outcome(false, "DigiLocker authorization was not completed.");
        }
        if (code == null || code.isBlank()) {
            link.markFailed();
            links.save(link);
            return new Outcome(false, "DigiLocker did not return an authorization code.");
        }
        DigiLockerGateway.LinkedToken token;
        try {
            token = gateway.exchange(code, link.getCodeVerifier());
        } catch (ProviderRejectedException e) {
            link.markFailed();
            links.save(link);
            return new Outcome(false, "DigiLocker rejected the authorization code. Start again from the application.");
        } catch (ProviderUnavailableException e) {
            return new Outcome(false, "DigiLocker is not reachable now. Try again later.");
        }
        link.markLinked(cipher.encrypt(token.accessToken()),
                token.refreshToken() == null ? null : cipher.encrypt(token.refreshToken()),
                token.expiresAt(), token.consentValidTill(), now);
        links.save(link);
        grantConsent.grantFromDigiLocker(link.getUserId());
        audit.record(null, "DIGILOCKER_LINKED", "USER", link.getUserId(), "link=" + link.getId());
        return new Outcome(true, "DigiLocker account linked. You can return to the application.");
    }
}
