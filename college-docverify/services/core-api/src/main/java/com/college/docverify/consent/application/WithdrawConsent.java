package com.college.docverify.consent.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.consent.domain.Consent;
import com.college.docverify.consent.domain.ConsentRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** DELETE /consents/{id}: withdraws the consent. The row is kept as a record. */
@Service
public class WithdrawConsent {

    private final ConsentRepository consents;
    private final AuditRecorder audit;
    private final Clock clock;

    public WithdrawConsent(ConsentRepository consents, AuditRecorder audit, Clock clock) {
        this.consents = consents;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public void execute(CurrentUser me, UUID consentId) {
        Consent consent = consents.findById(consentId)
                .filter(c -> c.isOwnedBy(me.id()))
                .orElseThrow(() -> DocVerifyException.notFound("Consent not found."));
        if (!consent.isActive()) {
            return;
        }
        consent.withdraw(clock.instant());
        consents.save(consent);
        audit.record(me, "CONSENT_WITHDRAWN", "CONSENT", consent.getId(), "purpose=" + consent.getPurpose());
    }
}