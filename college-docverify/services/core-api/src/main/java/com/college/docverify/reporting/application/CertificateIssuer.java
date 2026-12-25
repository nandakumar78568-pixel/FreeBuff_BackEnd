package com.college.docverify.reporting.application;

import com.college.docverify.reporting.domain.PublicCertificate;
import com.college.docverify.reporting.domain.PublicCertificateRepository;
import com.college.docverify.review.application.DecisionRecordedEvent;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/**
 * Issues a public check code when an application is approved. It listens to the decision event
 * inside the decision transaction, so the code and the approval commit together.
 */
@Service
public class CertificateIssuer {

    private final PublicCertificateRepository certificates;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public CertificateIssuer(PublicCertificateRepository certificates, Clock clock) {
        this.certificates = certificates;
        this.clock = clock;
    }

    @EventListener
    public void onDecision(DecisionRecordedEvent event) {
        if (event.applicationId() == null || !"APPROVE".equals(event.outcome())) {
            return;
        }
        if (certificates.findByApplication(event.applicationId()).isPresent()) {
            return;
        }
        Instant now = clock.instant();
        String code;
        do {
            code = newCode();
        } while (certificates.findByCode(code).isPresent());
        certificates.save(PublicCertificate.issue(code, event.applicationId(), event.decisionId(), now));
    }

    private String newCode() {
        byte[] bytes = new byte[8];
        random.nextBytes(bytes);
        return "DVC-" + HexFormat.of().withUpperCase().formatHex(bytes);
    }
}
