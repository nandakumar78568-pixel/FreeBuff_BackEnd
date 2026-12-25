package com.college.docverify.verification.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import com.college.docverify.verification.domain.DigiLockerGateway;
import com.college.docverify.verification.domain.DigiLockerLink;
import com.college.docverify.verification.domain.DigiLockerLinkRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * POST /api/v1/digilocker/links. Makes a one-time state and a PKCE verifier for the applicant,
 * stores them and returns the DigiLocker consent URL. The applicant opens it in the browser and
 * approves access on DigiLocker; DigiLocker then sends the browser to the callback endpoint.
 */
@Service
public class StartDigiLockerLink {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final DigiLockerGateway gateway;
    private final DigiLockerLinkRepository links;
    private final AuditRecorder audit;
    private final Clock clock;

    public StartDigiLockerLink(DigiLockerGateway gateway, DigiLockerLinkRepository links, AuditRecorder audit,
            Clock clock) {
        this.gateway = gateway;
        this.links = links;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public DigiLockerLinkView execute(CurrentUser me) {
        if (!me.is(Role.APPLICANT)) {
            throw DocVerifyException.forbidden("Only an applicant can link a DigiLocker account.");
        }
        if (!gateway.configured()) {
            throw DocVerifyException.serviceUnavailable("digilocker-not-configured", "DigiLocker is not configured",
                    "DigiLocker is not configured on this server.");
        }
        String state = randomToken(32);
        String verifier = randomToken(48);
        Instant now = clock.instant();
        DigiLockerLink link = links.save(DigiLockerLink.start(me.id(), state, verifier, now));
        audit.record(me, "DIGILOCKER_LINK_STARTED", "USER", me.id(), "link=" + link.getId());
        return new DigiLockerLinkView(link.getId(), gateway.authorizeUrl(state, pkceChallenge(verifier)),
                now.plusSeconds(DigiLockerLink.PENDING_TTL_SECONDS));
    }

    static String pkceChallenge(String verifier) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String randomToken(int bytes) {
        byte[] value = new byte[bytes];
        RANDOM.nextBytes(value);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }
}
