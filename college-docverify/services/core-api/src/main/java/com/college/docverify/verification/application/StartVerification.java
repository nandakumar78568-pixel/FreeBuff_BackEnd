package com.college.docverify.verification.application;

import com.college.docverify.admission.application.ApplicationLookup;
import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.model.DocumentType;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import com.college.docverify.documents.application.DocumentAnalysis;
import com.college.docverify.documents.application.DocumentSnapshot;
import com.college.docverify.verification.domain.VerificationProvider;
import com.college.docverify.verification.domain.VerificationRequest;
import com.college.docverify.verification.domain.VerificationRequestRepository;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * POST /documents/{id}/verification-requests. Chooses the provider by document type and queues the
 * request; the external call runs after commit, so a slow portal never holds the HTTP request.
 */
@Service
public class StartVerification {

    private final VerificationRequestRepository requests;
    private final DocumentAnalysis documents;
    private final ApplicationLookup applications;
    private final List<VerificationProvider> providers;
    private final AuditRecorder audit;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public StartVerification(VerificationRequestRepository requests, DocumentAnalysis documents,
            ApplicationLookup applications, List<VerificationProvider> providers, AuditRecorder audit,
            ApplicationEventPublisher events, Clock clock) {
        this.requests = requests;
        this.documents = documents;
        this.applications = applications;
        this.providers = providers;
        this.audit = audit;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public VerificationRequestView execute(CurrentUser me, UUID documentId) {
        if (!me.is(Role.VERIFIER) && !me.is(Role.ADMISSION_OFFICER)) {
            throw DocVerifyException.forbidden("Only a verifier or admission officer can start source verification.");
        }
        DocumentSnapshot document = documents.document(documentId);
        applications.requireReadable(me, document.applicationId());
        VerificationProvider provider = choose(document.type());
        VerificationRequest saved = requests.save(VerificationRequest.start(document.applicationId(),
                document.documentId(), provider.name(), me.id(), clock.instant()));
        audit.record(me, "VERIFICATION_REQUESTED", "DOCUMENT", document.documentId(),
                "request=" + saved.getId() + " provider=" + provider.name());
        events.publishEvent(new VerificationRequestedEvent(saved.getId()));
        return VerificationRequestView.from(saved);
    }

    private VerificationProvider choose(DocumentType type) {
        for (VerificationProvider provider : providers) {
            if (provider.supports(type)) {
                return provider;
            }
        }
        return providers.stream().filter(p -> p.name().equals("MANUAL")).findFirst()
                .orElseThrow(() -> DocVerifyException.serviceUnavailable("no-verification-provider",
                        "No verification provider", "No verification provider is registered on this server."));
    }
}
