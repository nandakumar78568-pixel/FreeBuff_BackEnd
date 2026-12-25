package com.college.docverify.consent.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.model.ConsentPurpose;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import com.college.docverify.consent.domain.Consent;
import com.college.docverify.consent.domain.ConsentRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** POST /consents. Granting a purpose that is already granted returns the existing consent. */
@Service
public class GrantConsent {

    private final ConsentRepository consents;
    private final AuditRecorder audit;
    private final Clock clock;
    private final String noticeVersion;

    public GrantConsent(ConsentRepository consents, AuditRecorder audit, Clock clock,
            @Value("${docverify.consent.notice-version:2026-12-v1}") String noticeVersion) {
        this.consents = consents;
        this.audit = audit;
        this.clock = clock;
        this.noticeVersion = noticeVersion;
    }

    @Transactional
    public ConsentView execute(CurrentUser me, ConsentPurpose purpose) {
        if (!me.is(Role.APPLICANT)) {
            throw DocVerifyException.forbidden("Only applicants give consent.");
        }
        Consent consent = consents.findActive(me.id(), purpose).orElseGet(() -> {
            Consent saved = consents.save(Consent.grant(me.id(), purpose, noticeVersion, clock.instant()));
            audit.record(me, "CONSENT_GRANTED", "CONSENT", saved.getId(), "purpose=" + purpose + " notice=" + noticeVersion);
            return saved;
        });
        return ConsentView.from(consent);
    }

    /**
     * Records the DIGILOCKER_FETCH consent after the applicant approved it on the DigiLocker
     * portal (OAuth callback). There is no logged-in actor in that browser callback, so the
     * audit row has no actor; the notice version names the source.
     */
    @Transactional
    public ConsentView grantFromDigiLocker(UUID userId) {
        Consent consent = consents.findActive(userId, ConsentPurpose.DIGILOCKER_FETCH).orElseGet(() -> {
            Consent saved = consents.save(Consent.grant(userId, ConsentPurpose.DIGILOCKER_FETCH,
                    "digilocker-oauth", clock.instant()));
            audit.record(null, "CONSENT_GRANTED", "CONSENT", saved.getId(),
                    "purpose=DIGILOCKER_FETCH notice=digilocker-oauth");
            return saved;
        });
        return ConsentView.from(consent);
    }
}